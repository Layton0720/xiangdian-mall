package com.xiangdian.mall.service;

import java.util.Map;

public interface InventoryService {

    Map<String, Object> lock(com.xiangdian.mall.dto.InventoryLockDTO dto);

    Map<String, Object> release(Long orderId);

    Map<String, Object> deduct(Long orderId);
}
