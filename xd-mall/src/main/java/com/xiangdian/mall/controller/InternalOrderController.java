package com.xiangdian.mall.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.xiangdian.mall.common.Result;
import com.xiangdian.mall.service.OrderService;
import com.xiangdian.mall.vo.TimeoutCancelVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 超时取消订单（内部接口 / 定时任务调用）
 */
@Tag(name = "09 超时取消（内部）")
@RestController
@RequestMapping("/internal/orders")
@RequiredArgsConstructor
public class InternalOrderController {

    private final OrderService orderService;

    @Operation(summary = "超时未支付订单取消（内部）")
    @PostMapping("/{orderId}/timeout-cancel")
    public Result<TimeoutCancelVO> timeoutCancel(@PathVariable Long orderId) {
        return Result.ok(orderService.timeoutCancel(orderId));
    }
}
