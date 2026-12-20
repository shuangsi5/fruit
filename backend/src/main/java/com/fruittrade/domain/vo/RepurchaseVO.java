package com.fruittrade.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 复购到期提醒 VO。 */
@Data
public class RepurchaseVO {

    private Long productId;
    private String productName;
    private String mainImage;
    private BigDecimal price;
    private String unit;
    /** 上次购买日期 */
    private LocalDate lastPurchaseDate;
    /** 平均复购周期（天） */
    private Integer cycleDays;
    /** 距今天数 */
    private Integer daysSinceLast;
    /** 是否到期（距今天数 >= 周期） */
    private Boolean due;
    private String reason;
}
