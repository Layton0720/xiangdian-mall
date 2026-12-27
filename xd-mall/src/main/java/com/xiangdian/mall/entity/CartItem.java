package com.xiangdian.mall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 购物车项表（t_cart_item）
 */
@Data
@TableName("t_cart_item")
public class CartItem {

    /** 购物车项ID */
    @TableId(type = IdType.AUTO)
    private Long cartItemId;

    /** 购物车ID */
    private Long cartId;

    /** SKU ID */
    private Long skuId;

    /** 数量 */
    private Integer quantity;

    /** 是否选中:1是 0否 */
    private Integer selected;

    /** 状态:VALID有效 ORDERED已下单 DELETED已删除 */
    private String status;

    /** 加购时间 */
    private LocalDateTime createdAt;

}
