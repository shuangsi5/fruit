package com.fruittrade.domain.vo;

import lombok.Data;

import java.util.List;

/** 平台数据总览 VO。 */
@Data
public class OverviewVO {

    /** 用户统计：总数 / 区间新增 ~~~ */
    private UserStatVO users;

    /** 商家统计：总数 / 待审核 / 营业中 ~~~ */
    private MerchantStatVO merchants;

    /** 订单统计：累计 / 今日 / 销售额 ~~~ */
    private OrderStatVO orders;

    /** 售后统计：总数 / 待处理 / 平台待介入 ~~~ */
    private AfterSaleStatVO afterSales;

    /** 投诉统计：总数 / 待处理 ~~~ */
    private ComplaintStatVO complaints;

    /** 按日订单量与销售额趋势，供 ECharts 看板渲染 ~~~ */
    private List<TrendPointVO> trend;
}
