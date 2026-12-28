package com.fruittrade.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fruittrade.domain.entity.Cart;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;

public interface CartMapper extends BaseMapper<Cart> {

    /**
     * 物理删除购物车项。购物车表对 (user_id, product_id) 建了唯一索引，
     * 逻辑删除会占用唯一索引导致同商品无法再次加入，故此处直接物理删除。
     */
    @Delete("DELETE FROM cart WHERE id = #{id} AND user_id = #{userId} AND deleted = 0")
    int deletePhysical(@Param("id") Long id, @Param("userId") Long userId);
}
