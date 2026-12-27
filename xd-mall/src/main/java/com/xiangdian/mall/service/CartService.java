package com.xiangdian.mall.service;

import com.xiangdian.mall.dto.CartItemAddDTO;
import com.xiangdian.mall.dto.CartItemUpdateDTO;
import com.xiangdian.mall.vo.CartItemAddVO;
import com.xiangdian.mall.vo.CartItemUpdateVO;
import com.xiangdian.mall.vo.CartVO;

import java.util.Map;

public interface CartService {

    CartItemAddVO addItem(CartItemAddDTO dto);

    CartVO getCart();

    CartItemUpdateVO updateItem(Long cartItemId, CartItemUpdateDTO dto);

    Map<String, Object> deleteItem(Long cartItemId);
}
