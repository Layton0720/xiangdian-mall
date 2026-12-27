package com.xiangdian.mall.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.xiangdian.mall.common.PageResult;
import com.xiangdian.mall.common.Result;
import com.xiangdian.mall.dto.AgreeReturnDTO;
import com.xiangdian.mall.dto.ConfirmRefundDTO;
import com.xiangdian.mall.service.AfterSaleService;
import com.xiangdian.mall.vo.AfterSaleDetailVO;
import com.xiangdian.mall.vo.AgreeReturnVO;
import com.xiangdian.mall.vo.ConfirmRefundVO;
import com.xiangdian.mall.vo.SellerAfterSaleVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * 售后（卖家端，需卖家登录）：查看售后单、同意退货、确认收货并退款
 */
@Tag(name = "13 售后（卖家）")
@RestController
@RequestMapping("/seller/after-sales")
@RequiredArgsConstructor
public class SellerAfterSaleController {

    private final AfterSaleService afterSaleService;

    @Operation(summary = "卖家售后列表")
    @GetMapping
    public Result<PageResult<SellerAfterSaleVO>> list(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(afterSaleService.sellerPage(status, page, size));
    }

    @Operation(summary = "卖家查看售后详情")
    @GetMapping("/{afterSaleId}")
    public Result<AfterSaleDetailVO> detail(@PathVariable Long afterSaleId) {
        return Result.ok(afterSaleService.sellerDetail(afterSaleId));
    }

    @Operation(summary = "卖家同意退货")
    @PostMapping("/{afterSaleId}/agree-return")
    public Result<AgreeReturnVO> agreeReturn(@PathVariable Long afterSaleId,
                                             @Valid @RequestBody AgreeReturnDTO dto) {
        return Result.ok(afterSaleService.agreeReturn(afterSaleId, dto));
    }

    @Operation(summary = "卖家确认收货并退款")
    @PostMapping("/{afterSaleId}/confirm-refund")
    public Result<ConfirmRefundVO> confirmRefund(@PathVariable Long afterSaleId,
                                                 @RequestBody ConfirmRefundDTO dto) {
        return Result.ok(afterSaleService.confirmRefund(afterSaleId, dto));
    }
}
