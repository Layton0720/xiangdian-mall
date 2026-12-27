package com.xiangdian.mall.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiangdian.mall.dto.WechatNotifyDTO;
import com.xiangdian.mall.entity.Payment;
import com.xiangdian.mall.vo.PrepayVO;

public interface PaymentService extends IService<Payment> {

    /** 微信预支付：生成支付单（INIT）并返回预支付参数 */
    PrepayVO prepay(Long orderId);

    /** 微信支付回调：验签 → 幂等 → 推进订单 → 扣减锁定库存，返回 SUCCESS */
    String handleWechatNotify(WechatNotifyDTO dto);
}
