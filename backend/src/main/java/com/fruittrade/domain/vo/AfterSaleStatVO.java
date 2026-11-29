package com.fruittrade.domain.vo;

import lombok.Data;

/**
 * 平台数据总览-售后统计（含平台待介入量）。 ~~~
 */
@Data
public class AfterSaleStatVO {

    /** 售后单总数 ~~~ */
    private Long total;

    /** 待处理售后单数（待审核 + 平台待介入） ~~~ */
    private Long pending;

    /** 平台待介入售后单数（status=5） ~~~ */
    private Long platformPending;
}
