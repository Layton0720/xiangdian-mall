package com.xiangdian.mall.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class CartVO {

    private List<CartItemVO> items;

    /** 已选中商品合计 */
    private Integer selectedAmount;

    /** 全部有效商品合计 */
    private Integer totalAmount;
}
