package com.xiangdian.mall.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.Map;

@Data
@AllArgsConstructor
public class OrderItemVO {

    private Long itemId;

    private Long skuId;

    private String title;

    private Map<String, Object> specs;

    private String mainImage;

    private Integer price;

    private Integer quantity;

    private Integer amount;
}
