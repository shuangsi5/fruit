package com.fruittrade.domain.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 平台销售报表-商家排行项（跨商家销售额聚合）。 ~~~
 */
@Data
public class MerchantRankVO {

    /** 商家ID ~~~ */
    private Long merchantId;

    /** 商家名称 ~~~ */
    private String merchantName;

    /** 销售额 ~~~ */
    private BigDecimal sales;

    /** 订单数 ~~~ */
    private Long orders;

    /** 销售件数 ~~~ */
    private Long units;
}
