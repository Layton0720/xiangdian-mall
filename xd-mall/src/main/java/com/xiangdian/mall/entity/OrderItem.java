package com.xiangdian.mall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 订单明细表（t_order_item）
 */
@Data
@TableName("t_order_item")
public class OrderItem {

    /** 明细ID */
    @TableId(type = IdType.AUTO)
    private Long itemId;

    /** 订单ID */
    private Long orderId;

    /** SKU ID */
    private Long skuId;

    /** 商品快照(标题/规格/主图) */
    private String productSnapshot;

    /** 数量 */
    private Integer quantity;

    /** 单价(分) */
    private Integer price;

    /** 小计金额(分) */
    private Integer amount;

}
