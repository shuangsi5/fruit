package com.fruittrade.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fruittrade.common.BusinessException;
import com.fruittrade.common.ErrorCode;
import com.fruittrade.common.PageResult;
import com.fruittrade.domain.dto.AuditDTO;
import com.fruittrade.domain.entity.AfterSale;
import com.fruittrade.domain.entity.AuditRecord;
import com.fruittrade.domain.entity.Merchant;
import com.fruittrade.domain.entity.Orders;
import com.fruittrade.domain.entity.SysUser;
import com.fruittrade.domain.vo.AdminAfterSaleVO;
import com.fruittrade.mapper.AfterSaleMapper;
import com.fruittrade.mapper.AuditRecordMapper;
import com.fruittrade.mapper.MerchantMapper;
import com.fruittrade.mapper.OrdersMapper;
import com.fruittrade.mapper.SysUserMapper;
import com.fruittrade.service.AdminAfterSaleService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 平台售后介入服务实现：超时转入、主动介入、平台裁决，全过程写 audit_record。 ~~~
 */
@Service
public class AdminAfterSaleServiceImpl implements AdminAfterSaleService {

    /** 平台介入中：商家超时未处理或平台主动介入后的中间状态 ~~~ */
    private static final int STATUS_PLATFORM = 5;

    /** 系统自动流转时的操作人占位（audit_record.auditor_id 非空） ~~~ */
    private static final long SYSTEM_AUDITOR = 0L;

    private final AfterSaleMapper afterSaleMapper;
    private final OrdersMapper ordersMapper;
    private final SysUserMapper sysUserMapper;
    private final MerchantMapper merchantMapper;
    private final AuditRecordMapper auditRecordMapper;

    /** 商家处理售后时限，默认 48 小时，可在 application.yml 覆盖 ~~~ */
    @Value("${after-sale.handle-timeout-hours:48}")
    private int handleTimeoutHours;

    public AdminAfterSaleServiceImpl(AfterSaleMapper afterSaleMapper, OrdersMapper ordersMapper,
                                     SysUserMapper sysUserMapper, MerchantMapper merchantMapper,
                                     AuditRecordMapper auditRecordMapper) {
        this.afterSaleMapper = afterSaleMapper;
        this.ordersMapper = ordersMapper;
        this.sysUserMapper = sysUserMapper;
        this.merchantMapper = merchantMapper;
        this.auditRecordMapper = auditRecordMapper;
    }

    @Override
    public PageResult<AdminAfterSaleVO> list(Integer status, Boolean overdueOnly, String keyword,
                                             Long pageNum, Long pageSize) {
        long num = pageNum == null || pageNum < 1 ? 1 : pageNum;
        long size = pageSize == null || pageSize < 1 ? 10 : pageSize;
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();

        // 只看超时单：先筛出待审核单，再按申请时间判定是否超过商家处理时限 ~~~
        if (Boolean.TRUE.equals(overdueOnly)) {
            LambdaQueryWrapper<AfterSale> q = new LambdaQueryWrapper<AfterSale>()
                    .eq(AfterSale::getStatus, 0)
                    .eq(AfterSale::getDeleted, 0)
                    .like(kw != null, AfterSale::getAfterSaleNo, kw)
                    .orderByAsc(AfterSale::getCreateTime);
            List<AfterSale> pending = afterSaleMapper.selectList(q);
            List<AfterSale> overdue = pending.stream()
                    .filter(this::isOverdue)
                    .collect(Collectors.toList());
            int from = (int) Math.min(overdue.size(), (num - 1) * size);
            int to = (int) Math.min(overdue.size(), from + size);
            List<AdminAfterSaleVO> records = overdue.isEmpty()
                    ? new ArrayList<>()
                    : toVOList(overdue.subList(from, to));
            return PageResult.of(records, overdue.size(), num, size);
        }

        LambdaQueryWrapper<AfterSale> q = new LambdaQueryWrapper<AfterSale>()
                .eq(AfterSale::getDeleted, 0)
                .eq(status != null, AfterSale::getStatus, status)
                .like(kw != null, AfterSale::getAfterSaleNo, kw)
                .orderByDesc(AfterSale::getId);
        IPage<AfterSale> page = afterSaleMapper.selectPage(new Page<>(num, size), q);
        List<AdminAfterSaleVO> records = toVOList(page.getRecords());
        return PageResult.of(records, page.getTotal(), num, size);
    }

    @Override
    @Transactional
    public Map<String, Object> intervene(Long id, String remark, Long adminId) {
        AfterSale as = requireAfterSale(id);
        int before = as.getStatus() == null ? 0 : as.getStatus();
        if (before != 0 && before != 4) {
            throw new BusinessException(ErrorCode.BIZ_FAILED, "仅待审核或已驳回的售后单可由平台介入"); // ~~~
        }
        String note = remark == null || remark.isBlank() ? "商家超时未处理，平台介入" : remark.trim(); // ~~~
        as.setStatus(STATUS_PLATFORM);
        as.setHandleRemark(note);
        as.setHandlerId(adminId);
        as.setHandleTime(LocalDateTime.now());
        afterSaleMapper.updateById(as);

        writeRecord(id, adminId, "INTERVENE", before, STATUS_PLATFORM, note);
        return result(as);
    }

    @Override
    @Transactional
    public Map<String, Object> arbitrate(Long id, AuditDTO dto, Long adminId) {
        AfterSale as = requireAfterSale(id);
        int before = as.getStatus() == null ? 0 : as.getStatus();
        if (before != 0 && before != 4 && before != STATUS_PLATFORM) {
            throw new BusinessException(ErrorCode.BIZ_FAILED, "该售后单当前状态不可由平台裁决"); // ~~~
        }
        int after = dto.getStatus() != null ? dto.getStatus()
                : ("REJECT".equalsIgnoreCase(dto.getAction()) ? 4 : 1);
        if (after != 1 && after != 4) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "裁决结果须为 1 通过或 4 驳回"); // ~~~
        }
        String remark = dto.effectiveRemark();
        if (remark == null || remark.isBlank()) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "裁决意见不能为空"); // ~~~
        }
        as.setStatus(after);
        as.setHandleRemark("【平台裁决】" + remark.trim()); // ~~~
        as.setHandlerId(adminId);
        as.setHandleTime(LocalDateTime.now());
        afterSaleMapper.updateById(as);

        writeRecord(id, adminId, after == 1 ? "APPROVE" : "REJECT", before, after, "【平台裁决】" + remark.trim());
        return result(as);
    }

    @Override
    @Transactional
    public int markTimeoutCases() {
        LocalDateTime deadline = LocalDateTime.now().minusHours(getHandleTimeoutHours());
        List<AfterSale> timeoutList = afterSaleMapper.selectList(new LambdaQueryWrapper<AfterSale>()
                .eq(AfterSale::getStatus, 0)
                .eq(AfterSale::getDeleted, 0)
                .isNotNull(AfterSale::getCreateTime)
                .le(AfterSale::getCreateTime, deadline));
        int count = 0;
        for (AfterSale as : timeoutList) {
            as.setStatus(STATUS_PLATFORM);
            String note = "商家超过 " + getHandleTimeoutHours() + " 小时未处理，系统自动转平台介入"; // ~~~
            as.setHandleRemark(note);
            as.setHandleTime(LocalDateTime.now());
            afterSaleMapper.updateById(as);
            writeRecord(as.getId(), SYSTEM_AUDITOR, "INTERVENE", 0, STATUS_PLATFORM, note);
            count++;
        }
        return count;
    }

    @Override
    public int getHandleTimeoutHours() {
        return handleTimeoutHours <= 0 ? 48 : handleTimeoutHours; // ~~~
    }

    /** 是否已超过商家处理时限 ~~~ */
    private boolean isOverdue(AfterSale as) {
        return as.getCreateTime() != null
                && Duration.between(as.getCreateTime(), LocalDateTime.now()).toHours() >= getHandleTimeoutHours();
    }

    private AfterSale requireAfterSale(Long id) {
        AfterSale as = afterSaleMapper.selectById(id);
        if (as == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "售后单不存在");
        }
        return as;
    }

    /** 写审核留痕：biz_type=AFTER_SALE ~~~ */
    private void writeRecord(Long bizId, Long auditorId, String action,
                             int before, int after, String remark) {
        AuditRecord record = new AuditRecord();
        record.setBizType("AFTER_SALE");
        record.setBizId(bizId);
        record.setAuditorId(auditorId);
        record.setAction(action);
        record.setBeforeStatus(before);
        record.setAfterStatus(after);
        record.setRemark(remark);
        record.setAuditTime(LocalDateTime.now());
        record.setDeleted(0);
        auditRecordMapper.insert(record);
    }

    private Map<String, Object> result(AfterSale as) {
        Map<String, Object> map = new HashMap<>();
        map.put("afterSaleId", as.getId());
        map.put("status", as.getStatus());
        map.put("statusText", statusText(as.getStatus()));
        return map;
    }

    /** 批量转换并回填订单编号、买家账号、商家名称 ~~~ */
    private List<AdminAfterSaleVO> toVOList(List<AfterSale> records) {
        if (records == null || records.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, String> orderNoMap = new HashMap<>();
        List<Long> orderIds = records.stream().map(AfterSale::getOrderId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (!orderIds.isEmpty()) {
            for (Orders order : ordersMapper.selectBatchIds(orderIds)) {
                orderNoMap.put(order.getId(), order.getOrderNo());
            }
        }
        Map<Long, String> userNameMap = new HashMap<>();
        List<Long> userIds = records.stream().map(AfterSale::getUserId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (!userIds.isEmpty()) {
            for (SysUser user : sysUserMapper.selectBatchIds(userIds)) {
                userNameMap.put(user.getId(), user.getUsername());
            }
        }
        Map<Long, String> merchantNameMap = new HashMap<>();
        List<Long> merchantIds = records.stream().map(AfterSale::getMerchantId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (!merchantIds.isEmpty()) {
            for (Merchant merchant : merchantMapper.selectBatchIds(merchantIds)) {
                merchantNameMap.put(merchant.getId(), merchant.getMerchantName());
            }
        }
        return records.stream().map(as -> {
            AdminAfterSaleVO vo = new AdminAfterSaleVO();
            vo.setId(as.getId());
            vo.setAfterSaleNo(as.getAfterSaleNo());
            vo.setOrderId(as.getOrderId());
            vo.setOrderNo(orderNoMap.get(as.getOrderId()));
            vo.setUserId(as.getUserId());
            vo.setUserName(userNameMap.get(as.getUserId()));
            vo.setMerchantId(as.getMerchantId());
            vo.setMerchantName(merchantNameMap.get(as.getMerchantId()));
            vo.setType(as.getType());
            vo.setTypeText(typeText(as.getType()));
            vo.setReason(as.getReason());
            vo.setDescription(as.getDescription());
            vo.setAmount(as.getAmount());
            vo.setStatus(as.getStatus());
            vo.setStatusText(statusText(as.getStatus()));
            vo.setHandleRemark(as.getHandleRemark());
            vo.setHandleTime(as.getHandleTime());
            vo.setCreateTime(as.getCreateTime());
            vo.setOverdue(as.getStatus() != null && as.getStatus() == 0 && isOverdue(as));
            vo.setOverdueHours(as.getCreateTime() == null ? 0L
                    : Math.max(0L, Duration.between(as.getCreateTime(), LocalDateTime.now()).toHours()));
            return vo;
        }).collect(Collectors.toList());
    }

    /** 售后状态文案：0 待审核 / 1 审核通过 / 2 处理中 / 3 已完成 / 4 已驳回 / 5 平台介入中 ~~~ */
    private String statusText(Integer status) {
        if (status == null) return "";
        return switch (status) {
            case 0 -> "待审核";
            case 1 -> "审核通过";
            case 2 -> "处理中";
            case 3 -> "已完成";
            case 4 -> "已驳回";
            case 5 -> "平台介入中";
            default -> "未知";
        };
    }

    /** 售后类型文案：1 仅退款 / 2 退货退款 / 3 换货 ~~~ */
    private String typeText(Integer type) {
        if (type == null) return "";
        return switch (type) {
            case 1 -> "仅退款";
            case 2 -> "退货退款";
            case 3 -> "换货";
            default -> "未知";
        };
    }
}
