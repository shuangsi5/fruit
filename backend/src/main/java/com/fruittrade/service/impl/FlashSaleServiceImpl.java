package com.fruittrade.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fruittrade.common.BusinessException;
import com.fruittrade.common.ErrorCode;
import com.fruittrade.domain.entity.FlashSale;
import com.fruittrade.domain.entity.Inventory;
import com.fruittrade.domain.entity.Product;
import com.fruittrade.domain.vo.FlashSaleVO;
import com.fruittrade.engine.FlashSaleEngine;
import com.fruittrade.mapper.FlashSaleMapper;
import com.fruittrade.mapper.InventoryMapper;
import com.fruittrade.mapper.ProductImageMapper;
import com.fruittrade.mapper.ProductMapper;
import com.fruittrade.service.FlashSaleService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 临期特卖服务：由临期预警自动建活动，用户端专区与结算折后价联动。
 */
@Slf4j
@Service
public class FlashSaleServiceImpl implements FlashSaleService {

    private final FlashSaleMapper flashSaleMapper;
    private final ProductMapper productMapper;
    private final InventoryMapper inventoryMapper;
    private final ProductImageMapper productImageMapper;
    private final FlashSaleEngine engine;

    @Value("${flash-sale.duration-hours:24}")
    private int durationHours;

    public FlashSaleServiceImpl(FlashSaleMapper flashSaleMapper, ProductMapper productMapper,
                                InventoryMapper inventoryMapper, ProductImageMapper productImageMapper,
                                FlashSaleEngine engine) {
        this.flashSaleMapper = flashSaleMapper;
        this.productMapper = productMapper;
        this.inventoryMapper = inventoryMapper;
        this.productImageMapper = productImageMapper;
        this.engine = engine;
    }

    @Override
    public List<FlashSaleVO> activeList(int limit) {
        LocalDateTime now = LocalDateTime.now();
        List<FlashSale> sales = flashSaleMapper.selectList(
                new LambdaQueryWrapper<FlashSale>()
                        .eq(FlashSale::getStatus, 1)
                        .eq(FlashSale::getDeleted, 0)
                        .orderByAsc(FlashSale::getEndTime));
        Map<Long, Product> products = productMapper.selectList(
                        new LambdaQueryWrapper<Product>().eq(Product::getDeleted, 0))
                .stream().collect(Collectors.toMap(Product::getId, Function.identity(), (a, b) -> a));
        Map<Long, Inventory> stocks = inventoryMapper.selectList(
                        new LambdaQueryWrapper<Inventory>().eq(Inventory::getDeleted, 0))
                .stream().collect(Collectors.toMap(Inventory::getProductId, Function.identity(), (a, b) -> a));

        List<FlashSaleVO> result = new ArrayList<>();
        for (FlashSale fs : sales) {
            Product p = products.get(fs.getProductId());
            if (p == null || !Integer.valueOf(1).equals(p.getStatus())) {
                continue;
            }
            // 到期活动自动视为失效（不改动数据库，避免读接口产生副作用）
            if (fs.getEndTime() != null && fs.getEndTime().isBefore(now)) {
                continue;
            }
            Inventory inv = stocks.get(p.getId());
            if (inv == null || inv.getStock() == null || inv.getStock() <= 0) {
                continue;
            }
            FlashSaleVO vo = toVO(fs, p, inv);
            if (vo.getRemainingDays() != null && vo.getRemainingDays() > 7) {
                continue;
            }
            result.add(vo);
        }
        result.sort(Comparator.comparingInt(FlashSaleVO::getRemainingDays));
        return result.stream().limit(Math.max(limit, 1)).collect(Collectors.toList());
    }

    @Override
    public List<FlashSaleVO> merchantList(Long merchantId) {
        List<FlashSale> sales = flashSaleMapper.selectList(
                new LambdaQueryWrapper<FlashSale>()
                        .eq(FlashSale::getMerchantId, merchantId)
                        .eq(FlashSale::getDeleted, 0)
                        .orderByDesc(FlashSale::getId));
        Map<Long, Product> products = productMapper.selectList(
                        new LambdaQueryWrapper<Product>().eq(Product::getDeleted, 0))
                .stream().collect(Collectors.toMap(Product::getId, Function.identity(), (a, b) -> a));
        List<FlashSaleVO> result = new ArrayList<>();
        for (FlashSale fs : sales) {
            Product p = products.get(fs.getProductId());
            if (p == null) {
                continue;
            }
            Inventory inv = inventoryMapper.selectOne(
                    new LambdaQueryWrapper<Inventory>()
                            .eq(Inventory::getProductId, p.getId())
                            .eq(Inventory::getDeleted, 0)
                            .last("limit 1"));
            result.add(toVO(fs, p, inv));
        }
        return result;
    }

    @Override
    @Transactional
    public int generateFromExpiring() {
        LocalDate today = LocalDate.now();
        List<Product> products = productMapper.selectList(
                new LambdaQueryWrapper<Product>()
                        .eq(Product::getStatus, 1)
                        .eq(Product::getDeleted, 0)
                        .isNotNull(Product::getProductionDate));
        List<FlashSale> active = flashSaleMapper.selectList(
                new LambdaQueryWrapper<FlashSale>()
                        .eq(FlashSale::getStatus, 1)
                        .eq(FlashSale::getDeleted, 0));
        List<Long> covered = active.stream()
                .filter(fs -> fs.getEndTime() == null || fs.getEndTime().isAfter(LocalDateTime.now()))
                .map(FlashSale::getProductId)
                .toList();

        int created = 0;
        LocalDateTime now = LocalDateTime.now();
        for (Product p : products) {
            if (covered.contains(p.getId())) {
                continue;
            }
            Inventory inv = inventoryMapper.selectOne(
                    new LambdaQueryWrapper<Inventory>()
                            .eq(Inventory::getProductId, p.getId())
                            .eq(Inventory::getDeleted, 0)
                            .last("limit 1"));
            if (inv == null || inv.getStock() == null || inv.getStock() <= 0) {
                continue;
            }
            int remainingDays = p.getShelfLifeDays()
                    - (int) ChronoUnit.DAYS.between(p.getProductionDate(), today);
            Integer discount = engine.discountPercent(remainingDays);
            if (discount == null) {
                continue;
            }
            BigDecimal original = p.getOriginalPrice() != null ? p.getOriginalPrice() : p.getPrice();
            FlashSale fs = new FlashSale();
            fs.setProductId(p.getId());
            fs.setMerchantId(p.getMerchantId());
            fs.setOriginalPrice(original);
            fs.setSalePrice(engine.salePrice(original, discount));
            fs.setReason(engine.reason(remainingDays, discount));
            fs.setStatus(1);
            fs.setSource("AUTO");
            fs.setStartTime(now);
            fs.setEndTime(now.plusHours(durationHours));
            fs.setCreateTime(now);
            fs.setUpdateTime(now);
            fs.setDeleted(0);
            flashSaleMapper.insert(fs);
            created++;
        }
        if (created > 0) {
            log.info("临期特卖自动生成：新建 {} 个活动", created);
        }
        return created;
    }

    @Override
    public BigDecimal effectivePrice(Long productId, BigDecimal originalPrice) {
        FlashSale fs = flashSaleMapper.selectOne(
                new LambdaQueryWrapper<FlashSale>()
                        .eq(FlashSale::getProductId, productId)
                        .eq(FlashSale::getStatus, 1)
                        .eq(FlashSale::getDeleted, 0)
                        .orderByDesc(FlashSale::getId)
                        .last("limit 1"));
        if (fs == null || fs.getSalePrice() == null) {
            return originalPrice;
        }
        if (fs.getEndTime() != null && fs.getEndTime().isBefore(LocalDateTime.now())) {
            return originalPrice;
        }
        return fs.getSalePrice();
    }

    @Override
    @Transactional
    public Long manualCreate(Long merchantId, Long productId, Integer discountPercent, Integer durationHours) {
        Product p = productMapper.selectById(productId);
        if (p == null || !p.getMerchantId().equals(merchantId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "商品不存在或非本商家商品");
        }
        int percent = discountPercent == null ? 80 : discountPercent;
        if (percent <= 0 || percent >= 100) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "折扣须在 1-99 之间");
        }
        BigDecimal original = p.getOriginalPrice() != null ? p.getOriginalPrice() : p.getPrice();
        int hours = durationHours == null || durationHours <= 0 ? 24 : durationHours;
        LocalDateTime now = LocalDateTime.now();
        FlashSale fs = new FlashSale();
        fs.setProductId(productId);
        fs.setMerchantId(merchantId);
        fs.setOriginalPrice(original);
        fs.setSalePrice(engine.salePrice(original, percent));
        fs.setReason("商家手动开启的特卖活动");
        fs.setStatus(1);
        fs.setSource("MANUAL");
        fs.setStartTime(now);
        fs.setEndTime(now.plusHours(hours));
        fs.setCreateTime(now);
        fs.setUpdateTime(now);
        fs.setDeleted(0);
        flashSaleMapper.insert(fs);
        return fs.getId();
    }

    @Override
    @Transactional
    public void end(Long merchantId, Long flashSaleId) {
        FlashSale fs = flashSaleMapper.selectById(flashSaleId);
        if (fs == null || !fs.getMerchantId().equals(merchantId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "活动不存在或非本商家活动");
        }
        fs.setStatus(2);
        fs.setEndTime(LocalDateTime.now());
        flashSaleMapper.updateById(fs);
    }

    private FlashSaleVO toVO(FlashSale fs, Product p, Inventory inv) {
        FlashSaleVO vo = new FlashSaleVO();
        vo.setId(fs.getId());
        vo.setProductId(p.getId());
        vo.setProductName(p.getName());
        vo.setMainImage(mainImage(p.getId()));
        vo.setUnit(p.getUnit());
        vo.setOrigin(p.getOrigin());
        vo.setOriginalPrice(fs.getOriginalPrice());
        vo.setSalePrice(fs.getSalePrice());
        if (fs.getOriginalPrice() != null && fs.getSalePrice() != null && fs.getOriginalPrice().compareTo(BigDecimal.ZERO) > 0) {
            vo.setDiscountPercent(fs.getSalePrice().multiply(BigDecimal.valueOf(100))
                    .divide(fs.getOriginalPrice(), 0, java.math.RoundingMode.HALF_UP).intValue());
        }
        if (p.getProductionDate() != null) {
            int remaining = p.getShelfLifeDays()
                    - (int) ChronoUnit.DAYS.between(p.getProductionDate(), LocalDate.now());
            vo.setRemainingDays(remaining);
        }
        vo.setReason(fs.getReason());
        vo.setStock(inv == null ? 0 : inv.getStock());
        vo.setSalesCount(p.getSalesCount());
        vo.setEndTime(fs.getEndTime());
        vo.setProductionDate(p.getProductionDate());
        vo.setShelfLifeDays(p.getShelfLifeDays());
        return vo;
    }

    private String mainImage(Long productId) {
        var first = productImageMapper.selectOne(
                new LambdaQueryWrapper<com.fruittrade.domain.entity.ProductImage>()
                        .eq(com.fruittrade.domain.entity.ProductImage::getProductId, productId)
                        .eq(com.fruittrade.domain.entity.ProductImage::getIsMain, 1)
                        .eq(com.fruittrade.domain.entity.ProductImage::getDeleted, 0)
                        .last("limit 1"));
        return first == null ? null : first.getUrl();
    }
}
