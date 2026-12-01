package com.fruittrade.controller;

import com.fruittrade.common.PageResult;
import com.fruittrade.common.Result;
import com.fruittrade.domain.dto.AuditDTO;
import com.fruittrade.domain.dto.UserStatusDTO;
import com.fruittrade.domain.vo.*;
import com.fruittrade.security.SecurityUtils;
import com.fruittrade.service.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 平台管理端接口：商家审核、用户管理、投诉处理、数据总览。
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final MerchantService merchantService;
    private final UserService userService;
    private final ComplaintService complaintService;
    private final ReportService reportService;

    public AdminController(MerchantService merchantService, UserService userService,
                           ComplaintService complaintService, ReportService reportService) {
        this.merchantService = merchantService;
        this.userService = userService;
        this.complaintService = complaintService;
        this.reportService = reportService;
    }

    /** 商家列表：审核状态 + 名称关键字筛选 ~~~ */
    @GetMapping("/merchants")
    public Result<PageResult<MerchantVO>> merchants(
            @RequestParam(value = "auditStatus", required = false) Integer auditStatus,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "pageNum", defaultValue = "1") Long pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Long pageSize) {
        return Result.ok(merchantService.list(auditStatus, keyword, pageNum, pageSize));
    }

    /** 商家资质审核：返回契约约定的 { merchantId, auditStatus, auditStatusText } ~~~ */
    @PostMapping("/merchants/{id}/audit")
    public Result<Map<String, Object>> auditMerchant(@PathVariable Long id, @Valid @RequestBody AuditDTO dto) {
        MerchantVO merchant = merchantService.audit(id, dto, SecurityUtils.getUserId());
        Map<String, Object> data = new HashMap<>();
        data.put("merchantId", merchant.getId());
        data.put("auditStatus", merchant.getAuditStatus());
        data.put("auditStatusText", merchant.getAuditStatusText());
        return Result.ok(data);
    }

    /** 商家资质审核轨迹（audit_record 留痕查询） ~~~ */
    @GetMapping("/merchants/{id}/audit-records")
    public Result<java.util.List<AuditRecordVO>> merchantAuditRecords(@PathVariable Long id) {
        return Result.ok(merchantService.auditRecords(id));
    }

    /** 用户列表：角色 + 状态 + 账号/手机号关键字筛选 ~~~ */
    @GetMapping("/users")
    public Result<PageResult<UserVO>> users(
            @RequestParam(value = "role", required = false) String role,
            @RequestParam(value = "status", required = false) Integer status,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "pageNum", defaultValue = "1") Long pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Long pageSize) {
        return Result.ok(userService.list(role, status, keyword, pageNum, pageSize));
    }

    /** 启用/禁用账号：返回 { userId, status } ~~~ */
    @PutMapping("/users/{id}/status")
    public Result<Map<String, Object>> updateUserStatus(@PathVariable Long id,
                                                        @Valid @RequestBody UserStatusDTO dto) {
        UserVO user = userService.updateStatus(id, dto.getStatus(), SecurityUtils.getUserId());
        Map<String, Object> data = new HashMap<>();
        data.put("userId", user.getId());
        data.put("status", user.getStatus());
        return Result.ok(data);
    }

    /** 投诉列表：状态 + 类型筛选 ~~~ */
    @GetMapping("/complaints")
    public Result<PageResult<ComplaintVO>> complaints(
            @RequestParam(value = "status", required = false) Integer status,
            @RequestParam(value = "type", required = false) Integer type,
            @RequestParam(value = "pageNum", defaultValue = "1") Long pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Long pageSize) {
        return Result.ok(complaintService.list(status, type, pageNum, pageSize));
    }

    @PostMapping("/complaints/{id}/handle")
    public Result<java.util.Map<String, Object>> handleComplaint(@PathVariable Long id,
                                                                  @Valid @RequestBody AuditDTO dto) {
        return Result.ok(complaintService.handle(id, dto, SecurityUtils.getUserId()));
    }

    /** 数据总览：分组统计 + 近 N 天趋势（契约 6.7） ~~~ */
    @GetMapping("/overview")
    public Result<OverviewVO> overview(@RequestParam(value = "days", defaultValue = "30") Integer days) {
        return Result.ok(reportService.overview(days == null ? 30 : days));
    }
}
