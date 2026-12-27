package com.xiangdian.mall.service;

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
import com.xiangdian.mall.service.impl.PaymentServiceImpl;
import com.xiangdian.mall.support.MybatisPlusTestSupport;
import com.xiangdian.mall.util.WechatSignUtil;
import com.xiangdian.mall.vo.PrepayVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * PaymentServiceImpl 单元测试（Mockito）。
 * 覆盖：微信预支付（状态校验、创建支付单）、支付回调（验签失败、首次回调推进订单并扣库存、重复回调幂等）。
 */
@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    private static final String ORDER_NO = "XD202612170007";
    private static final String TRANSACTION_ID = "4200002699122700001";

    @Mock
    private PaymentMapper paymentMapper;
    @Mock
    private OrderMapper orderMapper;
    @Mock
    private SkuMapper skuMapper;
    @Mock
    private InventoryLockMapper inventoryLockMapper;
    @Mock
    private NotificationService notificationService;

    private PaymentServiceImpl paymentService;

    @BeforeAll
    static void initTableInfo() {
        MybatisPlusTestSupport.initTableInfo(Payment.class, Order.class, InventoryLock.class);
    }

    @BeforeEach
    void setUp() {
        AuthContext.clear();
        paymentService = new PaymentServiceImpl(orderMapper, skuMapper, inventoryLockMapper, notificationService);
        ReflectionTestUtils.setField(paymentService, "baseMapper", paymentMapper);
    }

    @AfterEach
    void tearDown() {
        AuthContext.clear();
    }

    // ---------------------------------------------------------------- 微信预支付

    @Test
    @DisplayName("预支付：待支付订单生成预支付参数，并写入 INIT 支付单")
    void prepay_shouldCreateInitPayment() {
        AuthContext.set(1L, "BUYER");
        Order order = order(7L, "WAIT_PAY");
        when(orderMapper.selectById(7L)).thenReturn(order);
        when(paymentMapper.selectOne(any())).thenReturn(null);

        PrepayVO vo = paymentService.prepay(7L);

        assertEquals("wx_prepay_" + ORDER_NO, vo.getPrepayId());
        assertEquals("prepay_id=wx_prepay_" + ORDER_NO, vo.getPackageValue());
        assertEquals("RSA", vo.getSignType());
        assertNotNull(vo.getPaySign());
        assertNotNull(vo.getNonceStr());

        ArgumentCaptor<Payment> captor = ArgumentCaptor.forClass(Payment.class);
        verify(paymentMapper).insert(captor.capture());
        Payment saved = captor.getValue();
        assertEquals(Long.valueOf(7L), saved.getOrderId());
        assertEquals("INIT", saved.getStatus());
        assertEquals("WECHAT", saved.getChannel());
        assertEquals(Integer.valueOf(45800), saved.getAmount());
    }

    @Test
    @DisplayName("预支付：订单不是待支付状态，抛出 42203")
    void prepay_whenOrderNotWaitPay_throws42203() {
        AuthContext.set(1L, "BUYER");
        when(orderMapper.selectById(7L)).thenReturn(order(7L, "PAID"));

        BizException ex = assertThrows(BizException.class, () -> paymentService.prepay(7L));

        assertEquals(42203, ex.getCode());
        verifyNoInteractions(paymentMapper);
    }

    // ---------------------------------------------------------------- 支付回调

    @Test
    @DisplayName("支付回调：签名不正确，抛出 40100，不查库也不改订单")
    void handleNotify_invalidSign_throws40100() {
        WechatNotifyDTO dto = notifyDTO();
        dto.setSign("0123456789ABCDEF0123456789ABCDEF");

        BizException ex = assertThrows(BizException.class, () -> paymentService.handleWechatNotify(dto));

        assertEquals(40100, ex.getCode());
        verifyNoInteractions(paymentMapper, orderMapper, skuMapper, notificationService);
    }

    @Test
    @DisplayName("支付回调：验签通过，支付单改为 SUCCESS、订单改为 PAID、锁定库存扣减并通知买家")
    void handleNotify_success_updatesPaymentOrderAndStock() {
        WechatNotifyDTO dto = notifyDTO();
        dto.setSign(WechatSignUtil.sign(dto.getRawBody()));

        Payment pay = new Payment();
        pay.setPaymentId(4L);
        pay.setOrderId(7L);
        pay.setStatus("INIT");
        pay.setAmount(45800);

        InventoryLock lock = new InventoryLock();
        lock.setLockId(9L);
        lock.setOrderId(7L);
        lock.setSkuId(7L);
        lock.setQuantity(1);
        lock.setStatus("LOCKED");

        // 第一次按交易号查重（无记录），第二次按订单号取支付单
        when(paymentMapper.selectOne(any())).thenReturn(null, pay);
        when(orderMapper.selectOne(any())).thenReturn(order(7L, "WAIT_PAY"));
        when(orderMapper.markPaid(7L)).thenReturn(1);
        when(inventoryLockMapper.selectList(any())).thenReturn(Collections.singletonList(lock));

        String result = paymentService.handleWechatNotify(dto);

        assertEquals("SUCCESS", result);

        ArgumentCaptor<Payment> payCaptor = ArgumentCaptor.forClass(Payment.class);
        verify(paymentMapper).updateById(payCaptor.capture());
        Payment updated = payCaptor.getValue();
        assertEquals("SUCCESS", updated.getStatus());
        assertEquals(TRANSACTION_ID, updated.getTransactionId());
        assertEquals(dto.getRawBody(), updated.getCallbackRaw());
        assertNotNull(updated.getPaidAt());

        verify(orderMapper).markPaid(7L);
        verify(skuMapper).deductStock(7L, 1);
        verify(inventoryLockMapper).updateById(lock);
        assertEquals("DEDUCTED", lock.getStatus());
        verify(notificationService).create(eq(1L), eq("PAY_SUCCESS"), anyString(), contains(ORDER_NO));
    }

    @Test
    @DisplayName("支付回调：同一交易号重复通知，直接应答 SUCCESS，不重复推进订单")
    void handleNotify_duplicateTransaction_returnsSuccessDirectly() {
        WechatNotifyDTO dto = notifyDTO();
        dto.setSign(WechatSignUtil.sign(dto.getRawBody()));

        Payment processed = new Payment();
        processed.setPaymentId(4L);
        processed.setOrderId(7L);
        processed.setTransactionId(TRANSACTION_ID);
        processed.setStatus("SUCCESS");
        when(paymentMapper.selectOne(any())).thenReturn(processed);

        String result = paymentService.handleWechatNotify(dto);

        assertEquals("SUCCESS", result);
        verify(paymentMapper, never()).updateById(any(Payment.class));
        verifyNoInteractions(orderMapper, skuMapper, inventoryLockMapper, notificationService);
    }

    @Test
    @DisplayName("支付回调：交易状态不是 SUCCESS，只应答不处理业务")
    void handleNotify_notSuccessTradeState_doesNothing() {
        WechatNotifyDTO dto = notifyDTO();
        dto.setTradeState("CLOSED");
        dto.setSign(WechatSignUtil.sign(dto.getRawBody()));
        when(paymentMapper.selectOne(any())).thenReturn(null);

        String result = paymentService.handleWechatNotify(dto);

        assertEquals("SUCCESS", result);
        verify(paymentMapper, never()).updateById(any(Payment.class));
        verifyNoInteractions(orderMapper, skuMapper, notificationService);
    }

    // ---------------------------------------------------------------- 测试数据构造

    private WechatNotifyDTO notifyDTO() {
        String rawBody = "{\"outTradeNo\":\"" + ORDER_NO + "\",\"transactionId\":\"" + TRANSACTION_ID
                + "\",\"tradeState\":\"SUCCESS\",\"amount\":45800}";
        WechatNotifyDTO dto = new WechatNotifyDTO();
        dto.setOutTradeNo(ORDER_NO);
        dto.setTransactionId(TRANSACTION_ID);
        dto.setTradeState("SUCCESS");
        dto.setAmount(45800);
        dto.setCallbackTime("2026-12-27 10:00:00");
        dto.setRawBody(rawBody);
        return dto;
    }

    private Order order(Long orderId, String status) {
        Order order = new Order();
        order.setOrderId(orderId);
        order.setOrderNo(ORDER_NO);
        order.setBuyerId(1L);
        order.setSellerId(2L);
        order.setStatus(status);
        order.setPayAmount(45800);
        order.setPayDeadline(LocalDateTime.now().plusMinutes(20));
        return order;
    }
}