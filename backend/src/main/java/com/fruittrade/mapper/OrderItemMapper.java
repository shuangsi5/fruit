package com.fruittrade.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fruittrade.domain.entity.OrderItem;
import com.fruittrade.domain.vo.ProductSalesAgg;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface OrderItemMapper extends BaseMapper<OrderItem> {

    /** 近 N 日已支付订单中各商品的销量（已排除取消/售后单）。 */
    @Select("""
            SELECT oi.product_id AS productId, SUM(oi.quantity) AS qty
            FROM order_item oi
            JOIN orders o ON o.id = oi.order_id AND o.deleted = 0
            WHERE oi.deleted = 0 AND o.status IN (1, 2, 3)
              AND o.pay_time >= DATE_SUB(NOW(), INTERVAL #{days} DAY)
            GROUP BY oi.product_id
            """)
    List<ProductSalesAgg> salesByProductRecentDays(int days);
}
