package com.fruittrade.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fruittrade.domain.entity.Product;
import com.fruittrade.domain.entity.ProductImage;
import com.fruittrade.domain.vo.PurchaseHistory;
import com.fruittrade.domain.vo.RepurchaseVO;
import com.fruittrade.mapper.ProductImageMapper;
import com.fruittrade.mapper.ProductMapper;
import com.fruittrade.mapper.RepurchaseMapper;
import com.fruittrade.service.RepurchaseService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 复购到期提醒：按用户历史购买间隔估算周期，到期商品优先推荐。
 * 单次购买按默认周期（默认 14 天）估算；多次购买用平均间隔。
 */
@Service
public class RepurchaseServiceImpl implements RepurchaseService {

    private final RepurchaseMapper repurchaseMapper;
    private final ProductMapper productMapper;
    private final ProductImageMapper productImageMapper;

    @Value("${repurchase.default-cycle-days:14}")
    private int defaultCycleDays;

    public RepurchaseServiceImpl(RepurchaseMapper repurchaseMapper, ProductMapper productMapper,
                                 ProductImageMapper productImageMapper) {
        this.repurchaseMapper = repurchaseMapper;
        this.productMapper = productMapper;
        this.productImageMapper = productImageMapper;
    }

    @Override
    public List<RepurchaseVO> reminders(Long userId, int limit) {
        List<PurchaseHistory> history = repurchaseMapper.historyByUser(userId);
        if (history == null || history.isEmpty()) {
            return List.of();
        }
        Map<Long, Product> products = productMapper.selectList(
                        new LambdaQueryWrapper<Product>()
                                .eq(Product::getStatus, 1)
                                .eq(Product::getDeleted, 0))
                .stream().collect(Collectors.toMap(Product::getId, Function.identity(), (a, b) -> a));

        LocalDate today = LocalDate.now();
        List<RepurchaseVO> result = new ArrayList<>();
        for (PurchaseHistory h : history) {
            Product p = products.get(h.getProductId());
            if (p == null || h.getLastDate() == null) {
                continue;
            }
            int cycle = estimateCycle(h);
            int since = (int) ChronoUnit.DAYS.between(h.getLastDate(), today);
            RepurchaseVO vo = new RepurchaseVO();
            vo.setProductId(p.getId());
            vo.setProductName(p.getName());
            vo.setPrice(p.getPrice());
            vo.setUnit(p.getUnit());
            vo.setMainImage(mainImage(p.getId()));
            vo.setLastPurchaseDate(h.getLastDate());
            vo.setCycleDays(cycle);
            vo.setDaysSinceLast(since);
            boolean due = since >= cycle;
            vo.setDue(due);
            vo.setReason(due
                    ? "距上次购买已 " + since + " 天，通常 " + cycle + " 天吃完，该补货啦"
                    : "预计还有 " + (cycle - since) + " 天吃完，提前备货更划算");
            result.add(vo);
        }
        result.sort(Comparator
                .comparing(RepurchaseVO::getDue).reversed()
                .thenComparing(Comparator.comparingInt(RepurchaseVO::getDaysSinceLast).reversed()));
        return result.stream().limit(Math.max(limit, 1)).collect(Collectors.toList());
    }

    /** 多次购买用平均间隔；单次按默认周期。 */
    private int estimateCycle(PurchaseHistory h) {
        if (h.getTimes() == null || h.getTimes() < 2 || h.getFirstDate() == null || h.getLastDate() == null) {
            return defaultCycleDays;
        }
        long span = ChronoUnit.DAYS.between(h.getFirstDate(), h.getLastDate());
        int cycle = (int) Math.round(span / (double) (h.getTimes() - 1));
        return cycle <= 0 ? defaultCycleDays : cycle;
    }

    private String mainImage(Long productId) {
        ProductImage img = productImageMapper.selectOne(
                new LambdaQueryWrapper<ProductImage>()
                        .eq(ProductImage::getProductId, productId)
                        .eq(ProductImage::getIsMain, 1)
                        .eq(ProductImage::getDeleted, 0)
                        .last("limit 1"));
        return img == null ? null : img.getUrl();
    }
}
