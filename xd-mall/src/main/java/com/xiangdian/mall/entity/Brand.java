package com.xiangdian.mall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 品牌表（t_brand）
 */
@Data
@TableName("t_brand")
public class Brand {

    /** 品牌ID */
    @TableId(type = IdType.AUTO)
    private Long brandId;

    /** 品牌名称 */
    private String name;

    /** 品牌Logo地址 */
    private String logo;

    /** 状态:1启用 0停用 */
    private Integer status;

}
