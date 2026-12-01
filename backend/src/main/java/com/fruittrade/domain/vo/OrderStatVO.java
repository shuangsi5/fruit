package com.fruittrade.domain.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 平台数据总览-订单与销售额统计（跨商家订单聚合）。 ~~~
 */
@Data
public class OrderStatVO {

    /** 累计有效订单数 ~~~ */
    private Long total;

    /** 今日新增订单数 ~~~ */
    private Long today;

    /** 累计销售额（GMV） ~~~ */
    private BigDecimal totalSales;
}
