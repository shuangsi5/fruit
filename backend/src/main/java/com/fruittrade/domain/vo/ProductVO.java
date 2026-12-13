package com.fruittrade.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 商品列表项 VO。 */
@Data
public class ProductVO {

    private Long id;
    private String name;
    private String subtitle;
    private String mainImage;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private String unit;
    private String origin;
    private Integer salesCount;
    private Long merchantId;
    private String merchantName;
    private Integer status;
    private Long categoryId;
    private String categoryName;
    private Integer stock;
    /** 生产日期与剩余保质期天数（新鲜度进度条数据源） */
    private LocalDate productionDate;
    private Integer shelfLifeDays;
    private Integer remainingDays;
    /** 新鲜度百分比 0-100 */
    private Integer freshnessPercent;
    /** 是否处于临期特卖及折后价 */
    private Long flashSaleId;
    private BigDecimal flashSalePrice;
}
