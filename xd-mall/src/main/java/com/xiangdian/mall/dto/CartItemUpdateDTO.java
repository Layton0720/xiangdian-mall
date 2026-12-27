package com.xiangdian.mall.dto;

import lombok.Data;

/**
 * 修改购物车项：数量、是否选中，均可单独传
 */
@Data
public class CartItemUpdateDTO {

    private Integer quantity;

    private Boolean selected;
}
