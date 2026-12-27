package com.xiangdian.mall.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.xiangdian.mall.common.Result;
import com.xiangdian.mall.dto.CartItemAddDTO;
import com.xiangdian.mall.dto.CartItemUpdateDTO;
import com.xiangdian.mall.service.CartService;
import com.xiangdian.mall.vo.CartItemAddVO;
import com.xiangdian.mall.vo.CartItemUpdateVO;
import com.xiangdian.mall.vo.CartVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.Map;

/**
 * 购物车（需登录）
 */
@Tag(name = "07 购物车")
@RestController
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    /** 加入购物车：库存不足返回 40001 */
    @Operation(summary = "加入购物车")
    @PostMapping("/items")
    public Result<CartItemAddVO> add(@Valid @RequestBody CartItemAddDTO dto) {
        return Result.ok(cartService.addItem(dto));
    }

    @Operation(summary = "查看购物车")
    @GetMapping
    public Result<CartVO> cart() {
        return Result.ok(cartService.getCart());
    }

    /** 修改数量 / 选中状态 */
    @Operation(summary = "修改购物车项（数量 / 选中）")
    @PatchMapping("/items/{cartItemId}")
    public Result<CartItemUpdateVO> update(@PathVariable Long cartItemId,
                                           @RequestBody CartItemUpdateDTO dto) {
        return Result.ok(cartService.updateItem(cartItemId, dto));
    }

    /** 删除购物车项（逻辑删除） */
    @Operation(summary = "删除购物车项")
    @DeleteMapping("/items/{cartItemId}")
    public Result<Map<String, Object>> delete(@PathVariable Long cartItemId) {
        return Result.ok(cartService.deleteItem(cartItemId));
    }
}
