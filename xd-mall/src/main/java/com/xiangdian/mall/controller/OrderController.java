package com.xiangdian.mall.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.xiangdian.mall.common.PageResult;
import com.xiangdian.mall.common.Result;
import com.xiangdian.mall.dto.OrderCreateDTO;
import com.xiangdian.mall.dto.OrderPreviewDTO;
import com.xiangdian.mall.service.OrderService;
import com.xiangdian.mall.vo.OrderCreateVO;
import com.xiangdian.mall.vo.OrderDetailVO;
import com.xiangdian.mall.vo.OrderListVO;
import com.xiangdian.mall.vo.OrderPreviewVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * 订单：路径对应实验五 /orders 系列接口
 */
@Tag(name = "08 订单")
@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    /** 结算预览 */
    @Operation(summary = "结算预览")
    @PostMapping("/preview")
    public Result<OrderPreviewVO> preview(@Valid @RequestBody OrderPreviewDTO dto) {
        return Result.ok(orderService.preview(dto));
    }

    /** 提交订单：请求头 Idempotency-Key 保证重复提交只生成一笔订单 */
    @Operation(summary = "提交订单（Idempotency-Key 幂等）")
    @PostMapping
    public Result<OrderCreateVO> create(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody OrderCreateDTO dto) {
        return Result.ok(orderService.createOrder(dto, idempotencyKey));
    }

    /** 订单详情 */
    @Operation(summary = "订单详情")
    @GetMapping("/{orderId}")
    public Result<OrderDetailVO> detail(@PathVariable Long orderId) {
        return Result.ok(orderService.getDetail(orderId));
    }

    /** 确认收货：已支付 -> 已完成 */
    @Operation(summary = "确认收货")
    @PostMapping("/{orderId}/confirm")
    public Result<OrderDetailVO> confirm(@PathVariable Long orderId) {
        return Result.ok(orderService.confirmReceipt(orderId));
    }

    /** 买家订单列表：按状态分页（buyerId 不传时取登录用户） */
    @Operation(summary = "买家订单列表")
    @GetMapping
    public Result<PageResult<OrderListVO>> list(
            @RequestParam(required = false) Long buyerId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(orderService.pageOrders(buyerId, status, page, size));
    }
}
