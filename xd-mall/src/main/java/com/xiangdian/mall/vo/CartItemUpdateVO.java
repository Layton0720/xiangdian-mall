package com.xiangdian.mall.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class CartItemUpdateVO {

    private Long cartItemId;

    private Integer quantity;

    private Boolean selected;

    private Integer amount;
}
