package com.fruittrade.controller;

import com.fruittrade.common.Result;
import com.fruittrade.domain.vo.PlatformReportVO;
import com.fruittrade.service.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/**
 * 平台报表接口：跨订单与商品数据聚合后的销售报表输出（DFD-4「5 报表生成 → 管理员」）。 ~~~
 */
@RestController
@RequestMapping("/api/admin/reports")
public class AdminReportController {

    private final ReportService reportService;

    public AdminReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    /**
     * 平台销售报表。 ~~~
     *
     * @param startDate   开始日期，缺省近 30 天
     * @param endDate     结束日期，缺省今天
     * @param granularity DAY / WEEK / MONTH，缺省 DAY
     */
    @GetMapping("/sales")
    public Result<PlatformReportVO> sales(
            @RequestParam(value = "startDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(value = "endDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(value = "granularity", required = false) String granularity) {
        return Result.ok(reportService.platformSales(startDate, endDate, granularity));
    }
}
