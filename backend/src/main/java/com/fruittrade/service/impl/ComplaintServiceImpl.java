package com.fruittrade.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fruittrade.common.BusinessException;
import com.fruittrade.common.ErrorCode;
import com.fruittrade.common.PageResult;
import com.fruittrade.domain.dto.AuditDTO;
import com.fruittrade.domain.dto.ComplaintDTO;
import com.fruittrade.domain.entity.AuditRecord;
import com.fruittrade.domain.entity.Complaint;
import com.fruittrade.domain.entity.Merchant;
import com.fruittrade.domain.entity.SysUser;
import com.fruittrade.domain.vo.ComplaintVO;
import com.fruittrade.mapper.AuditRecordMapper;
import com.fruittrade.mapper.ComplaintMapper;
import com.fruittrade.mapper.MerchantMapper;
import com.fruittrade.mapper.SysUserMapper;
import com.fruittrade.service.ComplaintService;
import com.fruittrade.service.NumberGen;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 投诉服务实现。
 */
@Service
public class ComplaintServiceImpl implements ComplaintService {

    private final ComplaintMapper complaintMapper;
    private final AuditRecordMapper auditRecordMapper;

    /** 投诉受理台需要展示投诉人账号与被诉商家名称 ~~~ */
    private final SysUserMapper sysUserMapper;
    private final MerchantMapper merchantMapper;

    public ComplaintServiceImpl(ComplaintMapper complaintMapper, AuditRecordMapper auditRecordMapper,
                                SysUserMapper sysUserMapper, MerchantMapper merchantMapper) { // ~~~
        this.complaintMapper = complaintMapper;
        this.auditRecordMapper = auditRecordMapper;
        this.sysUserMapper = sysUserMapper; // ~~~
        this.merchantMapper = merchantMapper; // ~~~
    }

    @Override
    public Long create(Long userId, ComplaintDTO dto) {
        Complaint c = new Complaint();
        c.setComplaintNo(NumberGen.complaintNo());
        c.setUserId(userId);
        c.setMerchantId(dto.getMerchantId());
        c.setOrderId(dto.getOrderId());
        c.setType(dto.getType());
        c.setContent(dto.getContent());
        c.setImages(dto.getImages() == null ? null : String.join(",", dto.getImages()));
        c.setStatus(0);
        c.setDeleted(0);
        complaintMapper.insert(c);
        return c.getId();
    }

    /**
     * 投诉受理列表：状态 + 类型筛选，倒序，并回填投诉人/商家名称。 ~~~
     */
    @Override
    public PageResult<ComplaintVO> list(Integer status, Integer type, Long pageNum, Long pageSize) {
        LambdaQueryWrapper<Complaint> q = new LambdaQueryWrapper<Complaint>()
                .eq(Complaint::getDeleted, 0)
                .orderByDesc(Complaint::getId);
        if (status != null) {
            q.eq(Complaint::getStatus, status);
        }
        if (type != null) {
            q.eq(Complaint::getType, type); // ~~~
        }
        IPage<Complaint> page = complaintMapper.selectPage(new Page<>(pageNum, pageSize), q);
        Map<Long, String> userMap = loadUserNames(page.getRecords());
        Map<Long, String> merchantMap = loadMerchantNames(page.getRecords()); // ~~~
        return PageResult.of(page.convert(c -> toVO(c, userMap.get(c.getUserId()), merchantMap.get(c.getMerchantId()))));
    }

    @Override
    public PageResult<ComplaintVO> userList(Long userId, Long pageNum, Long pageSize) {
        IPage<Complaint> page = complaintMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<Complaint>()
                        .eq(Complaint::getUserId, userId)
                        .eq(Complaint::getDeleted, 0)
                        .orderByDesc(Complaint::getId));
        return PageResult.of(page.convert(this::toVO));
    }

    @Override
    @Transactional
    public Map<String, Object> handle(Long id, AuditDTO dto, Long adminId) {
        Complaint c = complaintMapper.selectById(id);
        if (c == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        // 契约 6.6：处理说明为必填，且已关闭的投诉不再重复处理 ~~~
        if (dto.effectiveRemark() == null || dto.effectiveRemark().isBlank()) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "处理说明不能为空"); // ~~~
        }
        if (c.getStatus() != null && (c.getStatus() == 2 || c.getStatus() == 3)) {
            throw new BusinessException(ErrorCode.BIZ_FAILED, "该投诉已处理完成"); // ~~~
        }
        int before = c.getStatus();
        // 契约 6.6：PROCESS→status=1(处理中)，CLOSE→status=2(已处理)
        int after = dto.getStatus() != null ? dto.getStatus()
                : ("CLOSE".equalsIgnoreCase(dto.getAction()) || "APPROVE".equalsIgnoreCase(dto.getAction())
                ? 2 : 1);
        c.setStatus(after);
        c.setHandleRemark(dto.effectiveRemark());
        c.setHandlerId(adminId);
        c.setHandleTime(LocalDateTime.now());
        complaintMapper.updateById(c);

        AuditRecord record = new AuditRecord();
        record.setBizType("COMPLAINT");
        record.setBizId(id);
        record.setAuditorId(adminId);
        record.setAction(after >= 2 ? "APPROVE" : "REJECT");
        record.setBeforeStatus(before);
        record.setAfterStatus(after);
        record.setRemark(dto.effectiveRemark());
        record.setAuditTime(LocalDateTime.now());
        record.setDeleted(0);
        auditRecordMapper.insert(record);

        // 契约 6.6 响应 data：{ complaintId, status, statusText }
        Map<String, Object> result = new HashMap<>();
        result.put("complaintId", c.getId());
        result.put("status", after);
        result.put("statusText", statusText(after));
        return result;
    }

    /** 批量取投诉人账号 ~~~ */
    private Map<Long, String> loadUserNames(List<Complaint> list) {
        List<Long> ids = list.stream().map(Complaint::getUserId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        Map<Long, String> map = new HashMap<>();
        if (ids.isEmpty()) {
            return map;
        }
        for (SysUser user : sysUserMapper.selectBatchIds(ids)) {
            map.put(user.getId(), user.getUsername());
        }
        return map;
    }

    /** 批量取被诉商家名称 ~~~ */
    private Map<Long, String> loadMerchantNames(List<Complaint> list) {
        List<Long> ids = list.stream().map(Complaint::getMerchantId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        Map<Long, String> map = new HashMap<>();
        if (ids.isEmpty()) {
            return map;
        }
        for (Merchant merchant : merchantMapper.selectBatchIds(ids)) {
            map.put(merchant.getId(), merchant.getMerchantName());
        }
        return map;
    }

    private ComplaintVO toVO(Complaint c) {
        return toVO(c, null, null);
    }

    /** 投诉实体 → 视图，补齐投诉人、商家与类型文案 ~~~ */
    private ComplaintVO toVO(Complaint c, String userName, String merchantName) {
        ComplaintVO vo = new ComplaintVO();
        vo.setId(c.getId());
        vo.setComplaintNo(c.getComplaintNo());
        vo.setUserId(c.getUserId());
        vo.setUserName(userName); // ~~~
        vo.setMerchantId(c.getMerchantId());
        vo.setMerchantName(merchantName); // ~~~
        vo.setOrderId(c.getOrderId());
        vo.setType(c.getType());
        vo.setTypeText(typeText(c.getType())); // ~~~
        vo.setContent(c.getContent());
        vo.setStatus(c.getStatus());
        vo.setStatusText(statusText(c.getStatus()));
        vo.setHandleRemark(c.getHandleRemark());
        vo.setHandleTime(c.getHandleTime());
        vo.setCreateTime(c.getCreateTime());
        return vo;
    }

    /** 投诉类型枚举文案（1 商品质量 / 2 服务态度 / 3 物流 / 4 其他） ~~~ */
    private String typeText(Integer type) {
        if (type == null) return "";
        return switch (type) {
            case 1 -> "商品质量";
            case 2 -> "服务态度";
            case 3 -> "物流问题";
            case 4 -> "其他";
            default -> "未知";
        };
    }

    private String statusText(Integer status) {
        if (status == null) return "";
        return switch (status) {
            case 0 -> "待处理";
            case 1 -> "处理中";
            case 2 -> "已处理";
            case 3 -> "已关闭";
            default -> "未知";
        };
    }
}
