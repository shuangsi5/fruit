package com.fruittrade.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 平台售后介入 VO：平台治理工作台的售后单视图（补买家、商家、订单编号与超时判定）。 ~~~
 */
@Data
public class AdminAfterSaleVO {

    /** 售后单ID ~~~ */
    private Long id;

    /** 售后单号 ~~~ */
    private String afterSaleNo;

    /** 订单ID ~~~ */
    private Long orderId;

    /** 订单编号 ~~~ */
    private String orderNo;

    /** 申请用户ID ~~~ */
    private Long userId;

    /** 申请用户账号 ~~~ */
    private String userName;

    /** 商家ID ~~~ */
    private Long merchantId;

    /** 商家名称 ~~~ */
    private String merchantName;

    /** 售后类型：1仅退款 2退货退款 3换货 ~~~ */
    private Integer type;

    /** 售后类型文案 ~~~ */
    private String typeText;

    /** 售后原因 ~~~ */
    private String reason;

    /** 问题描述 ~~~ */
    private String description;

    /** 申请金额 ~~~ */
    private BigDecimal amount;

    /** 状态：0待审核 1审核通过 2处理中 3已完成 4已驳回 5平台介入中 ~~~ */
    private Integer status;

    /** 状态文案 ~~~ */
    private String statusText;

    /** 处理意见 ~~~ */
    private String handleRemark;

    /** 处理时间 ~~~ */
    private LocalDateTime handleTime;

    /** 申请时间 ~~~ */
    private LocalDateTime createTime;

    /** 是否已超商家处理时限（48 小时） ~~~ */
    private Boolean overdue;

    /** 已等待小时数（申请至今，向下取整） ~~~ */
    private Long overdueHours;
}
