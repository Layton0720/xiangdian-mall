package com.xiangdian.mall.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiangdian.mall.common.AuthContext;
import com.xiangdian.mall.common.BizException;
import com.xiangdian.mall.dto.WechatNotifyDTO;
import com.xiangdian.mall.entity.InventoryLock;
import com.xiangdian.mall.entity.Order;
import com.xiangdian.mall.entity.Payment;
import com.xiangdian.mall.mapper.InventoryLockMapper;
import com.xiangdian.mall.mapper.OrderMapper;
import com.xiangdian.mall.mapper.PaymentMapper;
import com.xiangdian.mall.mapper.SkuMapper;
import com.xiangdian.mall.service.NotificationService;
import com.xiangdian.mall.service.PaymentService;
import com.xiangdian.mall.util.WechatSignUtil;
import com.xiangdian.mall.vo.PrepayVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl extends ServiceImpl<PaymentMapper, Payment>
        implements PaymentService {

    private final OrderMapper orderMapper;
    private final SkuMapper skuMapper;
    private final InventoryLockMapper inventoryLockMapper;
    private final NotificationService notificationService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PrepayVO prepay(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BizException(40407, "订单不存在");
        }
        Long currentUserId = AuthContext.getUserId();
        if (currentUserId != null && !currentUserId.equals(order.getBuyerId())) {
            throw new BizException(40302, "无权支付该订单");
        }
        if (!"WAIT_PAY".equals(order.getStatus())) {
            throw new BizException(42203, "订单状态不是待支付");
        }
        if (order.getPayDeadline() != null && order.getPayDeadline().isBefore(LocalDateTime.now())) {
            throw new BizException(42204, "订单已超过支付截止时间");
        }
        Payment pay = lambdaQuery().eq(Payment::getOrderId, orderId)
                .eq(Payment::getStatus, "INIT")
                .orderByDesc(Payment::getPaymentId)
                .last("LIMIT 1").one();
        if (pay == null) {
            pay = new Payment();
            pay.setOrderId(orderId);
            pay.setChannel("WECHAT");
            pay.setAmount(order.getPayAmount());
            pay.setStatus("INIT");
            save(pay);
        }
        // 演示用：不真正调用微信统一下单，按订单号生成预支付参数
        String prepayId = "wx_prepay_" + order.getOrderNo();
        String timeStamp = String.valueOf(System.currentTimeMillis() / 1000);
        String nonceStr = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        String packageValue = "prepay_id=" + prepayId;
        String paySign = WechatSignUtil.sign(prepayId + "|" + timeStamp + "|" + nonceStr);
        return new PrepayVO(prepayId, timeStamp, nonceStr, packageValue, "RSA", paySign);
    }

    /** 回调处理：验签 → 幂等 → 推进订单 → 扣减锁定库存 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public String handleWechatNotify(WechatNotifyDTO dto) {
        // 1. 验签，伪造的回调直接拒绝
        if (!WechatSignUtil.verify(dto.getRawBody(), dto.getSign())) {
            throw new BizException(40100, "回调验签失败");
        }
        // 2. 幂等：该交易号已处理过（SUCCESS）则直接返回成功
        Payment pay = lambdaQuery().eq(Payment::getTransactionId, dto.getTransactionId()).one();
        if (pay != null && "SUCCESS".equals(pay.getStatus())) {
            return "SUCCESS";
        }
        // 3. 非成功状态只应答不处理
        if (!"SUCCESS".equals(dto.getTradeState())) {
            return "SUCCESS";
        }
        // 4. 微信回调只带商户订单号，按订单号定位订单与支付单
        Order order = orderMapper.selectOne(new LambdaQueryWrapper<Order>()
                .eq(Order::getOrderNo, dto.getOutTradeNo()));
        if (order == null) {
            throw new BizException(40407, "订单不存在：" + dto.getOutTradeNo());
        }
        if (pay == null) {
            pay = lambdaQuery().eq(Payment::getOrderId, order.getOrderId())
                    .orderByDesc(Payment::getPaymentId).last("LIMIT 1").one();
        }
        if (pay == null) {
            throw new BizException(40408, "支付单不存在");
        }
        if ("SUCCESS".equals(pay.getStatus())) {
            return "SUCCESS";
        }
        pay.setTransactionId(dto.getTransactionId());
        pay.setStatus("SUCCESS");
        pay.setPaidAt(LocalDateTime.now());
        pay.setCallbackRaw(dto.getRawBody());
        updateById(pay);
        // 5. 仅待支付订单可改为已支付，影响行数为 0 说明已处理过（重复回调）
        if (orderMapper.markPaid(pay.getOrderId()) == 0) {
            return "SUCCESS";
        }
        // 6. 扣减锁定库存
        List<InventoryLock> locks = inventoryLockMapper.selectList(new LambdaQueryWrapper<InventoryLock>()
                .eq(InventoryLock::getOrderId, pay.getOrderId())
                .eq(InventoryLock::getStatus, "LOCKED"));
        for (InventoryLock lock : locks) {
            skuMapper.deductStock(lock.getSkuId(), lock.getQuantity());
            lock.setStatus("DEDUCTED");
            inventoryLockMapper.updateById(lock);
        }
        // 7. 推送支付成功通知
        notificationService.create(order.getBuyerId(), "PAY_SUCCESS", "支付成功",
                "订单 " + order.getOrderNo() + " 已支付成功");
        return "SUCCESS";
    }
}
