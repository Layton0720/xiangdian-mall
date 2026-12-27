package com.xiangdian.mall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiangdian.mall.entity.OrderItem;
import org.apache.ibatis.annotations.Mapper;

/**
 * t_order_item 数据访问接口（单表增删改查继承 BaseMapper）
 */
@Mapper
public interface OrderItemMapper extends BaseMapper<OrderItem> {
}
