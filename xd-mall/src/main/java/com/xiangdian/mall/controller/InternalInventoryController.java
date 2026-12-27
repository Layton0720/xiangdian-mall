package com.xiangdian.mall.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.xiangdian.mall.common.Result;
import com.xiangdian.mall.dto.InventoryLockDTO;
import com.xiangdian.mall.dto.OrderIdDTO;
import com.xiangdian.mall.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 库存内部接口：锁定 / 释放 / 扣减（仅供系统服务或定时任务调用）
 */
@Tag(name = "11 库存（内部）")
@RestController
@RequestMapping("/internal/inventory")
@RequiredArgsConstructor
public class InternalInventoryController {

    private final InventoryService inventoryService;

    @Operation(summary = "锁定库存（内部）")
    @PostMapping("/lock")
    public Result<Map<String, Object>> lock(@RequestBody InventoryLockDTO dto) {
        return Result.ok(inventoryService.lock(dto));
    }

    @Operation(summary = "释放锁定库存（内部）")
    @PostMapping("/release")
    public Result<Map<String, Object>> release(@RequestBody OrderIdDTO dto) {
        return Result.ok(inventoryService.release(dto.getOrderId()));
    }

    @Operation(summary = "扣减锁定库存（内部）")
    @PostMapping("/deduct")
    public Result<Map<String, Object>> deduct(@RequestBody OrderIdDTO dto) {
        return Result.ok(inventoryService.deduct(dto.getOrderId()));
    }
}
