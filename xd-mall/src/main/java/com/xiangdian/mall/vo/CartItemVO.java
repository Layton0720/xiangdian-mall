package com.xiangdian.mall.vo;

import lombok.Data;

import java.util.Map;

@Data
public class CartItemVO {

    private Long cartItemId;

    private Long skuId;

    private Long productId;

    private String title;

    private String mainImage;

    /** 规格键值对，如 {"颜色":"米白色","尺码":"M"} */
    private Map<String, Object> specs;

    private Integer price;

    private Integer quantity;

    private Boolean selected;

    private Integer availableStock;

    /** 小计 = price * quantity */
    private Integer amount;
}
