package com.fruittrade.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fruittrade.common.BusinessException;
import com.fruittrade.common.ErrorCode;
import com.fruittrade.common.PageResult;
import com.fruittrade.domain.dto.AuditDTO;
import com.fruittrade.domain.entity.AuditRecord;
import com.fruittrade.domain.entity.Merchant;
import com.fruittrade.domain.entity.SysUser;
import com.fruittrade.domain.vo.AuditRecordVO;
import com.fruittrade.domain.vo.MerchantVO;
import com.fruittrade.mapper.AuditRecordMapper;
import com.fruittrade.mapper.MerchantMapper;
import com.fruittrade.mapper.SysUserMapper;
import com.fruittrade.service.MerchantService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 商家管理服务实现（审核、列表）。
 */
@Service
public class MerchantServiceImpl implements MerchantService {

    private final MerchantMapper merchantMapper;
    private final AuditRecordMapper auditRecordMapper;

    /** 商家账号关联：审核时回写账号启停、列表回填登录账号 ~~~ */
    private final SysUserMapper sysUserMapper;

    public MerchantServiceImpl(MerchantMapper merchantMapper, AuditRecordMapper auditRecordMapper,
                               SysUserMapper sysUserMapper) { // ~~~
        this.merchantMapper = merchantMapper;
        this.auditRecordMapper = auditRecordMapper;
        this.sysUserMapper = sysUserMapper; // ~~~
    }

    /**
     * 商家列表：按审核状态 + 商家名称关键字筛选，并回填登录账号。 ~~~
     */
    @Override
    public PageResult<MerchantVO> list(Integer auditStatus, String keyword, Long pageNum, Long pageSize) {
        LambdaQueryWrapper<Merchant> q = new LambdaQueryWrapper<Merchant>()
                .eq(Merchant::getDeleted, 0)
                .orderByDesc(Merchant::getId);
        if (auditStatus != null) {
            q.eq(Merchant::getAuditStatus, auditStatus);
        }
        if (keyword != null && !keyword.isBlank()) {
            q.like(Merchant::getMerchantName, keyword.trim());
        }
        IPage<Merchant> page = merchantMapper.selectPage(new Page<>(pageNum, pageSize), q);
        Map<Long, String> userNameMap = loadUserNames(page.getRecords());
        return PageResult.of(page.convert(m -> toVO(m, userNameMap.get(m.getUserId()))));
    }

    /**
     * 资质审核：只允许对待审商家操作；通过后启用商家账号，并写 audit_record 留痕。 ~~~
     */
    @Override
    @Transactional
    public MerchantVO audit(Long id, AuditDTO dto, Long adminId) {
        Merchant merchant = merchantMapper.selectById(id);
        if (merchant == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "商家不存在");
        }
        int before = merchant.getAuditStatus() == null ? 0 : merchant.getAuditStatus();
        if (before != 0) {
            throw new BusinessException(ErrorCode.BIZ_FAILED, "该商家已审核，不能重复审核"); // ~~~
        }
        int after = dto.getStatus() != null ? dto.getStatus()
                : ("REJECT".equalsIgnoreCase(dto.getAction()) ? 2 : 1);
        if (after != 1 && after != 2) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "审核结果须为 1 通过或 2 驳回");
        }
        merchant.setAuditStatus(after);
        merchant.setAuditRemark(dto.effectiveRemark());
        merchant.setAuditTime(LocalDateTime.now());
        merchantMapper.updateById(merchant);

        // 审核结果决定商家账号能否使用：通过即启用；驳回不禁用账号，便于补交资料后重新提交 ~~~
        if (after == 1 && merchant.getUserId() != null) {
            SysUser user = sysUserMapper.selectById(merchant.getUserId());
            if (user != null && (user.getStatus() == null || user.getStatus() == 0)) {
                user.setStatus(1);
                sysUserMapper.updateById(user);
            }
        }

        AuditRecord record = new AuditRecord();
        record.setBizType("MERCHANT");
        record.setBizId(id);
        record.setAuditorId(adminId);
        record.setAction(after == 1 ? "APPROVE" : "REJECT");
        record.setBeforeStatus(before);
        record.setAfterStatus(after);
        record.setRemark(dto.effectiveRemark());
        record.setAuditTime(LocalDateTime.now());
        record.setDeleted(0);
        auditRecordMapper.insert(record);

        return toVO(merchant, nameOf(merchant.getUserId())); // ~~~
    }

    @Override
    public MerchantVO getByUserId(Long userId) {
        Merchant merchant = merchantMapper.selectOne(
                new LambdaQueryWrapper<Merchant>()
                        .eq(Merchant::getUserId, userId)
                        .eq(Merchant::getDeleted, 0)
                        .last("limit 1"));
        return merchant == null ? null : toVO(merchant);
    }

    /**
     * 审核轨迹：倒序返回该商家的全部审核记录，供平台端详情弹窗核对。 ~~~
     */
    @Override
    public List<AuditRecordVO> auditRecords(Long merchantId) {
        List<AuditRecord> records = auditRecordMapper.selectList(
                new LambdaQueryWrapper<AuditRecord>()
                        .eq(AuditRecord::getBizType, "MERCHANT")
                        .eq(AuditRecord::getBizId, merchantId)
                        .eq(AuditRecord::getDeleted, 0)
                        .orderByDesc(AuditRecord::getId));
        if (records.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> auditorIds = records.stream()
                .map(AuditRecord::getAuditorId).filter(Objects::nonNull).distinct()
                .collect(Collectors.toList());
        Map<Long, String> auditorMap = new HashMap<>();
        if (!auditorIds.isEmpty()) {
            for (SysUser user : sysUserMapper.selectBatchIds(auditorIds)) {
                auditorMap.put(user.getId(), user.getUsername());
            }
        }
        return records.stream().map(r -> {
            AuditRecordVO vo = new AuditRecordVO();
            vo.setId(r.getId());
            vo.setBizType(r.getBizType());
            vo.setBizId(r.getBizId());
            vo.setAuditorId(r.getAuditorId());
            vo.setAuditorName(auditorMap.get(r.getAuditorId()));
            vo.setAction(r.getAction());
            vo.setActionText(switch (r.getAction() == null ? "" : r.getAction()) {
                case "APPROVE" -> "审核通过";
                case "REJECT" -> "审核驳回";
                case "INTERVENE" -> "平台介入";
                default -> r.getAction();
            });
            vo.setBeforeStatus(r.getBeforeStatus());
            vo.setAfterStatus(r.getAfterStatus());
            vo.setRemark(r.getRemark());
            vo.setAuditTime(r.getAuditTime());
            return vo;
        }).collect(Collectors.toList());
    }

    /** 批量取登录账号：商家列表一页最多十条，按 userId 一次性查回 ~~~ */
    private Map<Long, String> loadUserNames(List<Merchant> merchants) {
        List<Long> userIds = merchants.stream()
                .map(Merchant::getUserId).filter(Objects::nonNull).distinct()
                .collect(Collectors.toList());
        Map<Long, String> map = new HashMap<>();
        if (userIds.isEmpty()) {
            return map;
        }
        for (SysUser user : sysUserMapper.selectBatchIds(userIds)) {
            map.put(user.getId(), user.getUsername());
        }
        return map;
    }

    private String nameOf(Long userId) {
        if (userId == null) {
            return null;
        }
        SysUser user = sysUserMapper.selectById(userId);
        return user == null ? null : user.getUsername();
    }

    private MerchantVO toVO(Merchant m) {
        return toVO(m, nameOf(m.getUserId()));
    }

    /** 商家实体 → 视图，补齐账号、执照图片与时间字段 ~~~ */
    private MerchantVO toVO(Merchant m, String userName) {
        MerchantVO vo = new MerchantVO();
        vo.setId(m.getId());
        vo.setUserId(m.getUserId());
        vo.setUserName(userName); // ~~~
        vo.setMerchantName(m.getMerchantName());
        vo.setLicenseNo(m.getLicenseNo());
        vo.setLicenseImage(m.getLicenseImage()); // ~~~
        vo.setContactPerson(m.getContactPerson());
        vo.setContactPhone(m.getContactPhone());
        vo.setAddress(m.getAddress());
        vo.setAuditStatus(m.getAuditStatus());
        vo.setAuditStatusText(m.getAuditStatus() == null ? "" :
                switch (m.getAuditStatus()) {
                    case 0 -> "待审核";
                    case 1 -> "审核通过";
                    case 2 -> "审核驳回";
                    default -> "未知";
                });
        vo.setAuditRemark(m.getAuditRemark());
        vo.setAuditTime(m.getAuditTime()); // ~~~
        vo.setStatus(m.getStatus());
        vo.setCreateTime(m.getCreateTime()); // ~~~
        return vo;
    }
}
