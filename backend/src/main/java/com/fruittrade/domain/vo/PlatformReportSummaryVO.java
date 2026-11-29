package com.fruittrade.domain.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 平台销售报表-汇总指标。 ~~~
 */
@Data
public class PlatformReportSummaryVO {

    /** 销售额合计 ~~~ */
    private BigDecimal totalSales;

    /** 订单数合计 ~~~ */
    private Long totalOrders;

    /** 销售件数合计 ~~~ */
    private Long totalUnits;

    /** 客单价（销售额 / 订单数） ~~~ */
    private BigDecimal avgOrderAmount;
}
