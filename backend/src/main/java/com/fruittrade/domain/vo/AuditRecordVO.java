package com.fruittrade.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 审核留痕 VO：读取 audit_record，用于商家资质审核轨迹查询（DFD-4 “写审核留痕”输出）。 ~~~
 */
@Data
public class AuditRecordVO {

    /** 记录ID ~~~ */
    private Long id;

    /** 业务类型：MERCHANT / AFTER_SALE / COMPLAINT ~~~ */
    private String bizType;

    /** 业务对象ID ~~~ */
    private Long bizId;

    /** 审核人ID ~~~ */
    private Long auditorId;

    /** 审核人账号 ~~~ */
    private String auditorName;

    /** 动作码：APPROVE / REJECT / INTERVENE ~~~ */
    private String action;

    /** 动作文案 ~~~ */
    private String actionText;

    /** 变更前状态 ~~~ */
    private Integer beforeStatus;

    /** 变更后状态 ~~~ */
    private Integer afterStatus;

    /** 审核意见 ~~~ */
    private String remark;

    /** 审核时间 ~~~ */
    private LocalDateTime auditTime;
}
