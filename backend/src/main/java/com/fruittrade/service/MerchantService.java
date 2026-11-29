package com.fruittrade.service;

import com.fruittrade.common.PageResult;
import com.fruittrade.domain.dto.AuditDTO;
import com.fruittrade.domain.vo.AuditRecordVO;
import com.fruittrade.domain.vo.MerchantVO;

import java.util.List;

public interface MerchantService {

    /**
     * 商家列表（平台审核列表）。 ~~~
     *
     * @param auditStatus 审核状态筛选：0 待审 / 1 通过 / 2 驳回，为空查全部
     * @param keyword     商家名称模糊搜索，可为空
     */
    PageResult<MerchantVO> list(Integer auditStatus, String keyword, Long pageNum, Long pageSize);

    /**
     * 资质审核：仅待审商家可审核，通过后同步启用商家账号并写审核留痕。 ~~~
     *
     * @return 审核后的商家视图（含 auditStatus、auditStatusText）
     */
    MerchantVO audit(Long id, AuditDTO dto, Long adminId);

    MerchantVO getByUserId(Long userId);

    /**
     * 商家资质审核轨迹（读 audit_record，biz_type=MERCHANT）。 ~~~
     */
    List<AuditRecordVO> auditRecords(Long merchantId);
}
