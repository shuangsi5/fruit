package com.fruittrade.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

/** 商家 VO。 */
@Data
public class MerchantVO {

    private Long id;
    private Long userId;

    /** 登录账号（列表展示用，按 userId 关联 sys_user） ~~~ */
    private String userName;

    private String merchantName;
    private String licenseNo;

    /** 营业执照图片地址，审核时供管理员核对 ~~~ */
    private String licenseImage;

    private String contactPerson;
    private String contactPhone;
    private String address;
    private Integer auditStatus;
    private String auditStatusText;
    private String auditRemark;

    /** 审核时间 ~~~ */
    private LocalDateTime auditTime;

    private Integer status;

    /** 入驻/提交时间 ~~~ */
    private LocalDateTime createTime;
}
