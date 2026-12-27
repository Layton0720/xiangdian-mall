package com.xiangdian.mall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiangdian.mall.entity.CartItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * t_cart_item 数据访问接口（单表增删改查继承 BaseMapper）
 */
@Mapper
public interface CartItemMapper extends BaseMapper<CartItem> {

    /** 下单成功：购物车项置为已下单 */
    @Update("<script>UPDATE t_cart_item SET status = 'ORDERED' WHERE status = 'VALID' "
            + "AND cart_item_id IN "
            + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>"
            + "</script>")
    int markOrdered(@Param("ids") List<Long> ids);
}
