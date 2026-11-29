package com.fruittrade.service;

import com.fruittrade.common.PageResult;
import com.fruittrade.domain.dto.ComplaintDTO;
import com.fruittrade.domain.dto.AuditDTO;
import com.fruittrade.domain.vo.ComplaintVO;

import java.util.Map;

public interface ComplaintService {
    Long create(Long userId, ComplaintDTO dto);

    /**
     * 投诉列表（平台受理台）。 ~~~
     *
     * @param status 状态筛选：0 待处理 / 1 处理中 / 2 已处理 / 3 已关闭，为空查全部
     * @param type   类型筛选：1 商品质量 / 2 服务态度 / 3 物流 / 4 其他，为空查全部
     */
    PageResult<ComplaintVO> list(Integer status, Integer type, Long pageNum, Long pageSize);

    PageResult<ComplaintVO> userList(Long userId, Long pageNum, Long pageSize);

    Map<String, Object> handle(Long id, AuditDTO dto, Long adminId);
}
