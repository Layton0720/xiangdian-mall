package com.xiangdian.mall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 商品表（t_product）
 */
@Data
@TableName("t_product")
public class Product {

    /** 商品ID */
    @TableId(type = IdType.AUTO)
    private Long productId;

    /** 卖家ID */
    private Long sellerId;

    /** 商品标题 */
    private String title;

    /** 分类ID */
    private Long categoryId;

    /** 品牌ID */
    private Long brandId;

    /** 主图地址 */
    private String mainImage;

    /** 图文详情 */
    private String detail;

    /** 展示价(分) */
    private Integer price;

    /** 总库存(各SKU之和) */
    private Integer totalStock;

    private String status;

    private String auditStatus;

    /** 创建时间 */
    private LocalDateTime createdAt;

}
