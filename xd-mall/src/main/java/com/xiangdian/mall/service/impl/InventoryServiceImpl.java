package com.xiangdian.mall.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiangdian.mall.common.BizException;
import com.xiangdian.mall.dto.InventoryItemDTO;
import com.xiangdian.mall.dto.InventoryLockDTO;
import com.xiangdian.mall.entity.InventoryLock;
import com.xiangdian.mall.entity.Order;
import com.xiangdian.mall.mapper.InventoryLockMapper;
import com.xiangdian.mall.mapper.OrderMapper;
import com.xiangdian.mall.mapper.SkuMapper;
import com.xiangdian.mall.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 库存内部接口：锁定 / 释放 / 扣减（供系统服务或定时任务调用）
 */
@Service
@RequiredArgsConstructor
public class InventoryServiceImpl implements InventoryService {

    private final OrderMapper orderMapper;
    private final SkuMapper skuMapper;
    private final InventoryLockMapper inventoryLockMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> lock(InventoryLockDTO dto) {
        Order order = orderMapper.selectById(dto.getOrderId());
        if (order == null) {
            throw new BizException(40407, "订单不存在");
        }
        if (dto.getItems() == null || dto.getItems().isEmpty()) {
            throw new BizException(40000, "锁定明细不能为空");
        }
        List<Long> lockIds = new ArrayList<>();
        for (InventoryItemDTO item : dto.getItems()) {
            if (item.getSkuId() == null || item.getQuantity() == null || item.getQuantity() < 1) {
                throw new BizException(40000, "锁定明细不完整");
            }
            if (skuMapper.lockStock(item.getSkuId(), item.getQuantity()) == 0) {
                throw new BizException(40001, "库存不足，skuId=" + item.getSkuId());
            }
            InventoryLock lock = new InventoryLock();
            lock.setOrderId(order.getOrderId());
            lock.setSkuId(item.getSkuId());
            lock.setQuantity(item.getQuantity());
            lock.setStatus("LOCKED");
            lock.setExpireAt(order.getPayDeadline());
            inventoryLockMapper.insert(lock);
            lockIds.add(lock.getLockId());
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("locked", true);
        data.put("lockIds", lockIds);
        data.put("expireAt", order.getPayDeadline());
        return data;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> release(Long orderId) {
        List<InventoryLock> locks = inventoryLockMapper.selectList(new LambdaQueryWrapper<InventoryLock>()
                .eq(InventoryLock::getOrderId, orderId)
                .eq(InventoryLock::getStatus, "LOCKED"));
        for (InventoryLock lock : locks) {
            skuMapper.releaseStock(lock.getSkuId(), lock.getQuantity());
            lock.setStatus("RELEASED");
            inventoryLockMapper.updateById(lock);
        }
        return Collections.<String, Object>singletonMap("released", true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> deduct(Long orderId) {
        List<InventoryLock> locks = inventoryLockMapper.selectList(new LambdaQueryWrapper<InventoryLock>()
                .eq(InventoryLock::getOrderId, orderId)
                .eq(InventoryLock::getStatus, "LOCKED"));
        for (InventoryLock lock : locks) {
            skuMapper.deductStock(lock.getSkuId(), lock.getQuantity());
            lock.setStatus("DEDUCTED");
            inventoryLockMapper.updateById(lock);
        }
        return Collections.<String, Object>singletonMap("deducted", true);
    }
}
