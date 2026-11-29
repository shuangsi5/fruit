package com.fruittrade.service;

import com.fruittrade.common.PageResult;
import com.fruittrade.domain.dto.AuditDTO;
import com.fruittrade.domain.vo.AdminAfterSaleVO;

import java.util.Map;

/**
 * 平台售后介入服务：DF-4 的「售后申诉介入」处理过程。 ~~~
 *
 * <p>状态口径在 DF-1 的 0~4 基础上增加 5 = 平台介入中：
 * 商家超时（默认 48 小时）未处理或平台主动介入时置 5，管理员裁决后回到 1（通过）或 4（驳回）。</p>
 */
public interface AdminAfterSaleService {

    /**
     * 平台售后工作台列表。 ~~~
     *
     * @param status      状态筛选，为空查全部
     * @param overdueOnly 只看超时未处理（status=0 且申请超过时限）
     * @param keyword     售后单号模糊搜索
     */
    PageResult<AdminAfterSaleVO> list(Integer status, Boolean overdueOnly, String keyword,
                                      Long pageNum, Long pageSize);

    /**
     * 平台主动介入：把待审核/已驳回的售后单转入平台介入中（status=5）。 ~~~
     */
    Map<String, Object> intervene(Long id, String remark, Long adminId);

    /**
     * 平台裁决：同意则转审核通过（1），拒绝则转已驳回（4），并写 audit_record 留痕。 ~~~
     */
    Map<String, Object> arbitrate(Long id, AuditDTO dto, Long adminId);

    /**
     * 批量把超时未处理的售后单转入平台介入（定时任务调用）。 ~~~
     *
     * @return 本次转入的单数
     */
    int markTimeoutCases();

    /** 商家处理时限（小时），用于前端展示与超时判定 ~~~ */
    int getHandleTimeoutHours();
}
