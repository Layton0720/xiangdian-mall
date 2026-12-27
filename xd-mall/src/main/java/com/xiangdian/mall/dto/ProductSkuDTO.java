package com.xiangdian.mall.dto;

import lombok.Data;

import java.util.Map;

/**
 * 发布商品时的规格
 */
@Data
public class ProductSkuDTO {

    private String color;

    private String size;

    /** 规格键值对，如 {"颜色":"米白色","尺码":"M"}；不传时由 color/size 组装 */
    private Map<String, String> specs;

    private Integer price;

    private Integer stock;
}
