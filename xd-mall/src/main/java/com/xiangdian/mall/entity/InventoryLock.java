package com.xiangdian.mall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 库存锁定记录表（t_inventory_lock）
 */
@Data
@TableName("t_inventory_lock")
public class InventoryLock {

    /** 锁定ID */
    @TableId(type = IdType.AUTO)
    private Long lockId;

    /** 订单ID */
    private Long orderId;

    /** SKU ID */
    private Long skuId;

    /** 锁定数量 */
    private Integer quantity;

    /** 状态:LOCKED锁定 DEDUCTED已扣减 RELEASED已释放 */
    private String status;

    /** 过期时间(与支付截止时间一致) */
    private LocalDateTime expireAt;

}
