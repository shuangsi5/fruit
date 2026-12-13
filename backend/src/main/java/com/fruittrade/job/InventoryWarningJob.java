package com.fruittrade.job;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fruittrade.domain.entity.Inventory;
import com.fruittrade.domain.entity.Product;
import com.fruittrade.domain.vo.ProductSalesAgg;
import com.fruittrade.engine.RuleBasedWarningEngine;
import com.fruittrade.engine.WarningResult;
import com.fruittrade.mapper.InventoryMapper;
import com.fruittrade.mapper.OrderItemMapper;
import com.fruittrade.mapper.ProductMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 定时预警扫描任务：每日扫描在售商品，调用预警引擎计算并回写 warning_level。
 */
@Slf4j
@Component
public class InventoryWarningJob {

    private final ProductMapper productMapper;
    private final InventoryMapper inventoryMapper;
    private final OrderItemMapper orderItemMapper;
    private final RuleBasedWarningEngine warningEngine;

    @Value("${warning.enabled:true}")
    private boolean enabled;

    /** 销量预测窗口（天），与预警引擎的损耗估算保持一致。 */
    @Value("${warning.sales-window-days:7}")
    private int salesWindowDays;

    public InventoryWarningJob(ProductMapper productMapper, InventoryMapper inventoryMapper,
                               OrderItemMapper orderItemMapper, RuleBasedWarningEngine warningEngine) {
        this.productMapper = productMapper;
        this.inventoryMapper = inventoryMapper;
        this.orderItemMapper = orderItemMapper;
        this.warningEngine = warningEngine;
    }

    @Scheduled(cron = "${warning.scan-cron:0 0 2 * * ?}")
    public void scan() {
        if (!enabled) {
            return;
        }
        try {
            List<Product> products = productMapper.selectList(
                    new LambdaQueryWrapper<Product>()
                            .eq(Product::getStatus, 1)
                            .eq(Product::getDeleted, 0));

            // 修复：按真实近 N 日销量计算损耗风险，不再传 0（传 0 会把所有在售商品误判为严重损耗）。
            Map<Long, Integer> recentSales = new HashMap<>();
            for (ProductSalesAgg agg : orderItemMapper.salesByProductRecentDays(salesWindowDays)) {
                if (agg.getProductId() != null && agg.getQty() != null) {
                    recentSales.put(agg.getProductId(), agg.getQty());
                }
            }

            int updated = 0;
            for (Product product : products) {
                Inventory inv = inventoryMapper.selectOne(
                        new LambdaQueryWrapper<Inventory>()
                                .eq(Inventory::getProductId, product.getId())
                                .eq(Inventory::getDeleted, 0)
                                .last("limit 1"));
                if (inv == null || product.getProductionDate() == null) {
                    continue;
                }
                int q7 = recentSales.getOrDefault(product.getId(), 0);
                WarningResult result = warningEngine.evaluate(
                        product.getProductionDate(), product.getShelfLifeDays(),
                        inv.getStock(), inv.getSafetyStock(), q7, LocalDate.now());
                if (inv.getWarningLevel() == null || inv.getWarningLevel() != result.getLevel()) {
                    inv.setWarningLevel(result.getLevel());
                    inventoryMapper.updateById(inv);
                    updated++;
                }
            }
            log.info("预警扫描完成，扫描 {} 个商品（近 {} 日销量样本 {} 个），更新 {} 条库存预警",
                    products.size(), salesWindowDays, recentSales.size(), updated);
        } catch (Exception e) {
            log.error("预警扫描任务执行失败", e);
        }
    }
}
