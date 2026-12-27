package com.xiangdian.mall.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.xiangdian.mall.common.PageResult;
import com.xiangdian.mall.common.Result;
import com.xiangdian.mall.service.ProductService;
import com.xiangdian.mall.vo.ProductDetailVO;
import com.xiangdian.mall.vo.ProductListVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 商品浏览（无需登录）：/products、/products/new-arrivals、/products/{productId}
 */
@Tag(name = "03 商品浏览")
@RestController
@RequestMapping("/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    /** 搜索商品：keyword、categoryId、page、size、sort */
    @Operation(summary = "搜索商品")
    @GetMapping
    public Result<PageResult<ProductListVO>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Result.ok(productService.pageOnShelf(keyword, categoryId, sort, page, size));
    }

    /** 新品首发列表 */
    @Operation(summary = "新品首发")
    @GetMapping("/new-arrivals")
    public Result<PageResult<ProductListVO>> newArrivals(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(productService.newArrivals(page, size));
    }

    /** 商品详情：图片 + SKU */
    @Operation(summary = "商品详情")
    @GetMapping("/{productId}")
    public Result<ProductDetailVO> detail(@PathVariable Long productId) {
        return Result.ok(productService.getDetail(productId));
    }
}
