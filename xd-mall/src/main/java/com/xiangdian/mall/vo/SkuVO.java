package com.xiangdian.mall.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.Map;

@Data
@AllArgsConstructor
public class SkuVO {

    private Long skuId;

    private String color;

    private String size;

    private Map<String, Object> specs;

    private Integer price;

    private Integer availableStock;
}
