package com.fruittrade.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 投诉 VO。 */
@Data
public class ComplaintVO {

    private Long id;
    private String complaintNo;
    private Long userId;

    /** 投诉人账号（平台受理台展示） ~~~ */
    private String userName;

    private Long merchantId;

    /** 被投诉商家名称（平台受理台展示） ~~~ */
    private String merchantName;

    private Long orderId;
    private Integer type;

    /** 投诉类型文案 ~~~ */
    private String typeText;

    private String content;
    private Integer status;
    private String statusText;
    private String handleRemark;
    private LocalDateTime handleTime;
    private LocalDateTime createTime;
}
