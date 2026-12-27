package com.xiangdian.mall.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class TimeoutCancelVO {

    private Long orderId;

    private String status;

    private Boolean inventoryReleased;

    private Boolean cartRestored;

    private Boolean notificationSent;
}
