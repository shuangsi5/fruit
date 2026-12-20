package com.fruittrade.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fruittrade.domain.entity.OrderItem;
import com.fruittrade.domain.vo.PurchaseHistory;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface RepurchaseMapper extends BaseMapper<OrderItem> {

    /** 用户已完成订单中各商品的购买次数与最近一次购买日期。 */
    @Select("""
            SELECT oi.product_id AS productId, SUM(oi.quantity) AS qty,
                   MAX(DATE(o.finish_time)) AS lastDate, MIN(DATE(o.finish_time)) AS firstDate,
                   COUNT(DISTINCT DATE(o.finish_time)) AS times
            FROM order_item oi
            JOIN orders o ON o.id = oi.order_id AND o.deleted = 0
            WHERE oi.deleted = 0 AND o.user_id = #{userId} AND o.status = 3
              AND o.finish_time IS NOT NULL
            GROUP BY oi.product_id
            """)
    List<PurchaseHistory> historyByUser(Long userId);
}
