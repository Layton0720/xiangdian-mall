package com.xiangdian.mall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 支付记录表（t_payment）
 */
@Data
@TableName("t_payment")
public class Payment {

    /** 支付ID */
    @TableId(type = IdType.AUTO)
    private Long paymentId;

    /** 订单ID */
    private Long orderId;

    /** 支付渠道:WECHAT微信支付 */
    private String channel;

    /** 微信交易号 */
    private String transactionId;

    /** 金额(分) */
    private Integer amount;

    /** 状态:INIT待支付 SUCCESS成功 CLOSED已关闭 REFUNDED已退款 */
    private String status;

    /** 支付/退款时间 */
    private LocalDateTime paidAt;

    /** 回调原文(验签与对账留证) */
    private String callbackRaw;

}
