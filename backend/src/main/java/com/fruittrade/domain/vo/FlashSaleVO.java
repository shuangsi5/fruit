package com.fruittrade.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 临期特卖专区条目 VO。 */
@Data
public class FlashSaleVO {

    private Long id;
    private Long productId;
    private String productName;
    private String mainImage;
    private String unit;
    private String origin;
    private BigDecimal originalPrice;
    private BigDecimal salePrice;
    /** 折扣百分比，如 70 表示 7 折 */
    private Integer discountPercent;
    private Integer remainingDays;
    private String reason;
    private Integer stock;
    private Integer salesCount;
    private LocalDateTime endTime;
    private LocalDate productionDate;
    private Integer shelfLifeDays;
}
