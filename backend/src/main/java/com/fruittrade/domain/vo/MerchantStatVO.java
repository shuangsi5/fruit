package com.fruittrade.domain.vo;

import lombok.Data;

/**
 * 平台数据总览-商家统计（DF-4 资质审核结果聚合）。 ~~~
 */
@Data
public class MerchantStatVO {

    /** 入驻商家总数 ~~~ */
    private Long total;

    /** 待审核商家数 ~~~ */
    private Long pendingAudit;

    /** 营业中商家数（审核通过且未停业） ~~~ */
    private Long active;
}
