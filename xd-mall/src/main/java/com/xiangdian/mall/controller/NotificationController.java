package com.xiangdian.mall.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.xiangdian.mall.common.Result;
import com.xiangdian.mall.service.NotificationService;
import com.xiangdian.mall.vo.NotificationPageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 站内通知（需登录）：列表、标记已读
 */
@Tag(name = "14 站内通知")
@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @Operation(summary = "通知列表")
    @GetMapping
    public Result<NotificationPageVO> list(
            @RequestParam(required = false) Boolean unreadOnly,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(notificationService.page(unreadOnly, page, size));
    }

    @Operation(summary = "通知标记已读")
    @PatchMapping("/{notificationId}/read")
    public Result<Map<String, Object>> read(@PathVariable Long notificationId) {
        return Result.ok(notificationService.markRead(notificationId));
    }
}
