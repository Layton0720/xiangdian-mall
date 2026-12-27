package com.xiangdian.mall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 订单表（t_order）
 */
@Data
@TableName("t_order")
public class Order {

    /** 订单ID */
    @TableId(type = IdType.AUTO)
    private Long orderId;

    /** 订单号 */
    private String orderNo;

    /** 买家ID */
    private Long buyerId;

    /** 卖家ID */
    private Long sellerId;

    /** 总金额(分) */
    private Integer totalAmount;

    /** 应付金额(分) */
    private Integer payAmount;

    private String status;

    /** 收货地址快照 */
    private String addressSnapshot;

    /** 支付截止时间(下单后30分钟) */
    private LocalDateTime payDeadline;

    /** 幂等键(请求头Idempotency-Key) */
    private String idempotencyKey;

    /** 创建时间 */
    private LocalDateTime createdAt;

}
