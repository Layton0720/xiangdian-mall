package com.xiangdian.mall.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.xiangdian.mall.common.PageResult;
import com.xiangdian.mall.common.Result;
import com.xiangdian.mall.dto.ProductPublishDTO;
import com.xiangdian.mall.service.ProductService;
import com.xiangdian.mall.vo.ProductPublishVO;
import com.xiangdian.mall.vo.SellerProductVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * 卖家商品管理（需卖家登录）：发布商品 / 提交审核、卖家商品列表
 */
@Tag(name = "04 卖家商品")
@RestController
@RequestMapping("/seller/products")
@RequiredArgsConstructor
public class SellerProductController {

    private final ProductService productService;

    @Operation(summary = "发布商品 / 提交审核")
    @PostMapping
    public Result<ProductPublishVO> publish(@Valid @RequestBody ProductPublishDTO dto) {
        return Result.ok(productService.publish(dto));
    }

    @Operation(summary = "卖家商品列表")
    @GetMapping
    public Result<PageResult<SellerProductVO>> list(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(productService.sellerPage(status, page, size));
    }
}
