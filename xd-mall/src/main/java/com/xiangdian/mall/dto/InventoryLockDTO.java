package com.xiangdian.mall.dto;

import lombok.Data;

import java.util.List;

/**
 * 锁定库存（内部接口）
 */
@Data
public class InventoryLockDTO {

    private Long orderId;

    private List<InventoryItemDTO> items;
}
