package com.fruittrade.domain.vo;

import lombok.Data;

/** 商品销量聚合结果（用于近 7 日销量统计）。 */
@Data
public class ProductSalesAgg {

    private Long productId;
    private Integer qty;
}
