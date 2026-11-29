package com.fruittrade.service;

import com.fruittrade.domain.vo.OverviewVO;
import com.fruittrade.domain.vo.PlatformReportVO;
import com.fruittrade.domain.vo.SalesReportVO;

import java.time.LocalDate;

public interface ReportService {
    SalesReportVO sales(Long merchantId);

    /**
     * 平台数据总览：跨用户/商家/订单/售后/投诉的聚合结果，含近 days 天趋势。 ~~~
     *
     * @param days 统计近 N 天，小于等于 0 时按 30 天处理
     */
    OverviewVO overview(int days);

    /**
     * 平台销售报表：按日期区间与粒度聚合销售额、订单量、销售件数，并给出商家排行与热销商品。 ~~~
     *
     * @param startDate   统计开始日期（含）
     * @param endDate     统计结束日期（含）
     * @param granularity 粒度：DAY / WEEK / MONTH，默认 DAY
     */
    PlatformReportVO platformSales(LocalDate startDate, LocalDate endDate, String granularity);
}
