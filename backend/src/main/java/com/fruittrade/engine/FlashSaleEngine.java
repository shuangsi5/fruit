package com.fruittrade.engine;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 临期特卖定价引擎（纯计算，便于独立单测）。
 * 保质期剩余天数 → 折扣率：>7 天不打折；(4,7] 85 折；(1,3] 7 折；<=0 天 5 折清仓。
 */
@Component
public class FlashSaleEngine {

    /** 折扣百分比：70 表示 7 折。返回 null 表示不该进入特卖。 */
    public Integer discountPercent(int remainingDays) {
        if (remainingDays > 7) {
            return null;
        }
        if (remainingDays > 3) {
            return 85;
        }
        if (remainingDays > 0) {
            return 70;
        }
        return 50;
    }

    /** 按折扣率计算折后价，保留 2 位小数（四舍五入）。 */
    public BigDecimal salePrice(BigDecimal originalPrice, Integer discountPercent) {
        if (originalPrice == null || discountPercent == null || discountPercent <= 0 || discountPercent >= 100) {
            return originalPrice;
        }
        return originalPrice.multiply(BigDecimal.valueOf(discountPercent))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    /** 生成推荐文案。 */
    public String reason(int remainingDays, Integer discountPercent) {
        if (discountPercent == null) {
            return "新鲜在售";
        }
        if (remainingDays <= 0) {
            return "今日到期清仓，5 折限时抢购";
        }
        if (remainingDays <= 3) {
            return "仅剩 " + remainingDays + " 天保质期，7 折减少浪费";
        }
        return "临近保质期 " + remainingDays + " 天，85 折尝鲜价";
    }
}
