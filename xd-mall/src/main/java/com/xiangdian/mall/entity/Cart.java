package com.xiangdian.mall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 购物车表（t_cart）
 */
@Data
@TableName("t_cart")
public class Cart {

    /** 购物车ID */
    @TableId(type = IdType.AUTO)
    private Long cartId;

    /** 用户ID */
    private Long userId;

    /** 创建时间 */
    private LocalDateTime createdAt;

}
