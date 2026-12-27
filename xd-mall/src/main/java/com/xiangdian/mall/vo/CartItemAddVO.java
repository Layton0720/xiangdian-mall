package com.xiangdian.mall.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class CartItemAddVO {

    private Long cartItemId;

    private Long skuId;

    private Integer quantity;

    /** ENOUGH 库存充足 */
    private String stockStatus;
}
