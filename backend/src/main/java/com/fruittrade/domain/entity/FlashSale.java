package com.fruittrade.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 临期特卖活动：由临期预警自动生成的限时折扣。
 * source=AUTO 表示系统自动建活动，MANUAL 表示商家手动创建。
 */
@Data
@TableName("flash_sale")
public class FlashSale {

    private Long id;
    private Long productId;
    private Long merchantId;
    private BigDecimal originalPrice;
    private BigDecimal salePrice;
    private String reason;
    /** 0未开始 1进行中 2已结束 */
    private Integer status;
    /** AUTO / MANUAL */
    private String source;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer deleted;
}
