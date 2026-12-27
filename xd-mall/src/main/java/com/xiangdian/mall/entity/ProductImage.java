package com.xiangdian.mall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 商品图片表（t_product_image）
 */
@Data
@TableName("t_product_image")
public class ProductImage {

    /** 图片ID */
    @TableId(type = IdType.AUTO)
    private Long imageId;

    /** 商品ID */
    private Long productId;

    /** 图片URL */
    private String url;

    /** 类型:1主图 2详情图 */
    private Integer type;

    /** 排序 */
    private Integer sort;

}
