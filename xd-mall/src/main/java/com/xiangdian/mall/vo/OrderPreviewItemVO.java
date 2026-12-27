package com.xiangdian.mall.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.Map;

@Data
@AllArgsConstructor
public class OrderPreviewItemVO {

    private Long skuId;

    private String title;

    private Map<String, Object> specs;

    private Integer quantity;

    private Integer price;

    private Integer amount;
}
