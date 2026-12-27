package com.xiangdian.mall.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.xiangdian.mall.common.Result;
import com.xiangdian.mall.dto.AuditDTO;
import com.xiangdian.mall.service.ProductService;
import com.xiangdian.mall.vo.ProductAuditVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * 商品审核结果回调（内部接口，供审核系统调用）
 */
@Tag(name = "05 商品审核（内部）")
@RestController
@RequestMapping("/internal/products")
@RequiredArgsConstructor
public class InternalProductController {

    private final ProductService productService;

    @Operation(summary = "商品审核回调（内部）")
    @PostMapping("/{productId}/audit")
    public Result<ProductAuditVO> audit(@PathVariable Long productId, @Valid @RequestBody AuditDTO dto) {
        return Result.ok(productService.audit(productId, dto));
    }
}
