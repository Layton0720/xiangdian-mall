package com.xiangdian.mall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 商品分类表（t_category）
 */
@Data
@TableName("t_category")
public class Category {

    /** 分类ID */
    @TableId(type = IdType.AUTO)
    private Long categoryId;

    /** 分类名称 */
    private String name;

    /** 父分类ID,0表示一级分类 */
    private Long parentId;

    /** 排序值 */
    private Integer sort;

    /** 状态:1启用 0停用 */
    private Integer status;

}
