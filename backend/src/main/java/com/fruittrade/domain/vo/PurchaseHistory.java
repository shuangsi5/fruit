package com.fruittrade.domain.vo;

import lombok.Data;

import java.time.LocalDate;

/** 用户购买某商品的历史聚合（复购周期计算输入）。 */
@Data
public class PurchaseHistory {

    private Long productId;
    private Integer qty;
    private LocalDate lastDate;
    private LocalDate firstDate;
    private Integer times;
}
