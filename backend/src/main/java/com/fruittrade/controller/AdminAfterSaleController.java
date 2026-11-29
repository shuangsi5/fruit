package com.fruittrade.controller;

import com.fruittrade.common.PageResult;
import com.fruittrade.common.Result;
import com.fruittrade.domain.dto.AuditDTO;
import com.fruittrade.domain.vo.AdminAfterSaleVO;
import com.fruittrade.security.SecurityUtils;
import com.fruittrade.service.AdminAfterSaleService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 平台售后介入接口：DF-4「售后申诉介入」的数据输出与裁决入口。 ~~~
 */
@RestController
@RequestMapping("/api/admin/after-sales")
public class AdminAfterSaleController {

    private final AdminAfterSaleService adminAfterSaleService;

    public AdminAfterSaleController(AdminAfterSaleService adminAfterSaleService) {
        this.adminAfterSaleService = adminAfterSaleService;
    }

    /** 售后工作台列表：status 为空查全部，overdueOnly=true 只看超时未处理 ~~~ */
    @GetMapping
    public Result<PageResult<AdminAfterSaleVO>> list(
            @RequestParam(value = "status", required = false) Integer status,
            @RequestParam(value = "overdueOnly", required = false) Boolean overdueOnly,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "pageNum", defaultValue = "1") Long pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Long pageSize) {
        return Result.ok(adminAfterSaleService.list(status, overdueOnly, keyword, pageNum, pageSize));
    }

    /** 商家处理时限，供前端提示「超过 N 小时自动转平台介入」 ~~~ */
    @GetMapping("/timeout-config")
    public Result<Map<String, Object>> timeoutConfig() {
        Map<String, Object> data = new HashMap<>();
        data.put("timeoutHours", adminAfterSaleService.getHandleTimeoutHours());
        return Result.ok(data);
    }

    /** 平台主动介入：待审核/已驳回 → 平台介入中 ~~~ */
    @PostMapping("/{id}/intervene")
    public Result<Map<String, Object>> intervene(@PathVariable Long id,
                                                 @RequestBody(required = false) AuditDTO dto) {
        String remark = dto == null ? null : dto.effectiveRemark();
        return Result.ok(adminAfterSaleService.intervene(id, remark, SecurityUtils.getUserId()));
    }

    /** 平台裁决：APPROVE 转审核通过，REJECT 转已驳回 ~~~ */
    @PostMapping("/{id}/arbitrate")
    public Result<Map<String, Object>> arbitrate(@PathVariable Long id,
                                                 @Valid @RequestBody AuditDTO dto) {
        return Result.ok(adminAfterSaleService.arbitrate(id, dto, SecurityUtils.getUserId()));
    }
}
