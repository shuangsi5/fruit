package com.fruittrade.domain.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 报表趋势点：总览与平台销售报表共用（ECharts 折线/柱状图的横轴数据）。 ~~~
 */
@Data
public class TrendPointVO {

    /** 时间粒度标识：按日为 yyyy-MM-dd、按周为周起始日、按月为 yyyy-MM ~~~ */
    private String date;

    /** 订单数 ~~~ */
    private Long orders;

    /** 销售额 ~~~ */
    private BigDecimal sales;

    /** 销售件数 ~~~ */
    private Long units;
}
