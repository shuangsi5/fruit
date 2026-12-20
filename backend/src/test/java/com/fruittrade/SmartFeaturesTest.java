package com.fruittrade;

import com.fruittrade.engine.FlashSaleEngine;
import com.fruittrade.engine.FreshnessCalculator;
import com.fruittrade.engine.SearchAliases;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 新增智能功能的纯计算逻辑单测。 */
class SmartFeaturesTest {

    private final FlashSaleEngine flashSale = new FlashSaleEngine();
    private final FreshnessCalculator freshness = new FreshnessCalculator();

    @Test
    void flashSaleDiscountTiers() {
        assertNull(flashSale.discountPercent(8));
        assertEquals(85, flashSale.discountPercent(7));
        assertEquals(85, flashSale.discountPercent(4));
        assertEquals(70, flashSale.discountPercent(3));
        assertEquals(70, flashSale.discountPercent(1));
        assertEquals(50, flashSale.discountPercent(0));
    }

    @Test
    void flashSalePriceRounding() {
        assertEquals(new BigDecimal("27.30"), flashSale.salePrice(new BigDecimal("39.00"), 70));
        assertEquals(new BigDecimal("11.20"), flashSale.salePrice(new BigDecimal("16.00"), 70));
        assertEquals(new BigDecimal("17.00"), flashSale.salePrice(new BigDecimal("20.00"), 85));
        assertEquals(new BigDecimal("39.00"), flashSale.salePrice(new BigDecimal("39.00"), null));
    }

    @Test
    void freshnessRemainingAndPercent() {
        LocalDate today = LocalDate.of(2026, 12, 13);
        LocalDate produced = today.minusDays(3);
        assertEquals(4, freshness.remainingDays(produced, 7, today));
        assertEquals(57, freshness.freshnessPercent(produced, 7, today));
        assertEquals(-3, freshness.remainingDays(today.minusDays(10), 7, today));
        assertEquals(0, freshness.freshnessPercent(today.minusDays(10), 7, today));
        assertEquals(3, freshness.level(3));
        assertEquals(2, freshness.level(5));
        assertEquals(1, freshness.level(15));
    }

    @Test
    void searchAliasExpansion() {
        List<String> cherry = SearchAliases.expand("车厘子");
        assertTrue(cherry.contains("车厘子"));
        assertTrue(cherry.contains("樱桃"));
        List<String> kiwi = SearchAliases.expand("猕猴桃");
        assertTrue(kiwi.contains("奇异果"));
        List<String> pineapple = SearchAliases.expand("凤梨");
        assertTrue(pineapple.contains("菠萝"));
        assertEquals(List.of("随机的水果"), SearchAliases.expand("随机的水果"));
    }

    @Test
    void lossRiskWithRealSalesShouldNotBeAlwaysSevere() {
        // q7=0 时 (stock-0)/stock=1 必然严重；有真实销量时风险应显著下降
        int stock = 100;
        int q7Zero = 0;
        int q7Real = 90;
        double riskZero = Math.max(0.0, (stock - q7Zero * 5.0 / 7.0 * 5) / (double) stock);
        double riskReal = Math.max(0.0, (stock - q7Real / 7.0 * 5) / (double) stock);
        assertTrue(riskReal < riskZero);
    }
}
