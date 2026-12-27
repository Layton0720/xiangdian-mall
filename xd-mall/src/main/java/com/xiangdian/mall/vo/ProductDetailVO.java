package com.xiangdian.mall.vo;

import lombok.Data;

import java.util.List;

@Data
public class ProductDetailVO {

    private Long productId;

    private Long sellerId;

    private String title;

    private Long categoryId;

    private Long brandId;

    private Integer price;

    private String mainImage;

    private String detail;

    private Integer totalStock;

    private String status;

    private List<String> mainImages;

    private List<String> detailImages;

    private List<SkuVO> skus;
}
