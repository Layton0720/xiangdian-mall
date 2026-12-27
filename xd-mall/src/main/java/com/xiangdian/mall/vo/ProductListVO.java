package com.xiangdian.mall.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ProductListVO {

    private Long productId;

    private String title;

    private Integer price;

    private String mainImage;
}
