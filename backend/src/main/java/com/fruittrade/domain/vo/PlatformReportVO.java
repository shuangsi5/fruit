package com.fruittrade.domain.vo;

import lombok.Data;

import java.util.List;

/**
 * 平台销售报表 VO：汇总指标 + 趋势 + 商家排行 + 热销商品（DF-4 报表生成输出）。 ~~~
 */
@Data
public class PlatformReportVO {

    /** 汇总指标 ~~~ */
    private PlatformReportSummaryVO summary;

    /** 按粒度聚合的趋势序列 ~~~ */
    private List<TrendPointVO> trend;

    /** 商家销售额排行（降序，最多 10 条） ~~~ */
    private List<MerchantRankVO> merchantRank;

    /** 平台热销商品排行（降序，最多 10 条） ~~~ */
    private List<TopProductVO> topProducts;
}
