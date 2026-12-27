package com.xiangdian.mall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 商品SKU表（t_sku）
 */
@Data
@TableName("t_sku")
public class Sku {

    /** SKU ID */
    @TableId(type = IdType.AUTO)
    private Long skuId;

    /** 商品ID */
    private Long productId;

    /** 颜色 */
    private String color;

    /** 尺码 */
    private String size;

    /** 规格JSON */
    private String specs;

    /** 价格(分) */
    private Integer price;

    /** 可售库存 */
    private Integer availableStock;

    /** 锁定库存 */
    private Integer lockedStock;

    /** 状态:1有效 0停用 */
    private Integer status;

}
