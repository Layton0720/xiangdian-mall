package com.xiangdian.mall.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.xiangdian.mall.common.AuthContext;
import com.xiangdian.mall.common.BizException;
import com.xiangdian.mall.dto.AfterSaleCreateDTO;
import com.xiangdian.mall.dto.AgreeReturnDTO;
import com.xiangdian.mall.dto.ConfirmRefundDTO;
import com.xiangdian.mall.dto.ReturnAddressDTO;
import com.xiangdian.mall.dto.ReturnShipmentDTO;
import com.xiangdian.mall.entity.AfterSale;
import com.xiangdian.mall.entity.Order;
import com.xiangdian.mall.entity.OrderItem;
import com.xiangdian.mall.entity.Payment;
import com.xiangdian.mall.entity.ReturnLogistics;
import com.xiangdian.mall.entity.Sku;
import com.xiangdian.mall.mapper.AfterSaleMapper;
import com.xiangdian.mall.mapper.OrderItemMapper;
import com.xiangdian.mall.mapper.OrderMapper;
import com.xiangdian.mall.mapper.PaymentMapper;
import com.xiangdian.mall.mapper.ProductMapper;
import com.xiangdian.mall.mapper.ReturnLogisticsMapper;
import com.xiangdian.mall.mapper.SkuMapper;
import com.xiangdian.mall.service.impl.AfterSaleServiceImpl;
import com.xiangdian.mall.support.MybatisPlusTestSupport;
import com.xiangdian.mall.vo.AfterSaleCreateVO;
import com.xiangdian.mall.vo.AgreeReturnVO;
import com.xiangdian.mall.vo.ConfirmRefundVO;
import com.xiangdian.mall.vo.ReturnShipmentVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * AfterSaleServiceImpl 单元测试（Mockito）。
 * 覆盖售后状态机：申请售后（期限校验）→ 卖家同意退货 → 买家寄回 → 卖家验货退款（或驳回）。
 */
@ExtendWith(MockitoExtension.class)
class AfterSaleServiceImplTest {

    @Mock
    private AfterSaleMapper afterSaleMapper;
    @Mock
    private OrderMapper orderMapper;
    @Mock
    private OrderItemMapper orderItemMapper;
    @Mock
    private ReturnLogisticsMapper returnLogisticsMapper;
    @Mock
    private SkuMapper skuMapper;
    @Mock
    private ProductMapper productMapper;
    @Mock
    private PaymentMapper paymentMapper;
    @Mock
    private NotificationService notificationService;

    private AfterSaleServiceImpl afterSaleService;

    @BeforeAll
    static void initTableInfo() {
        MybatisPlusTestSupport.initTableInfo(AfterSale.class, Payment.class);
    }

    @BeforeEach
    void setUp() {
        AuthContext.clear();
        afterSaleService = new AfterSaleServiceImpl(orderMapper, orderItemMapper, returnLogisticsMapper,
                skuMapper, productMapper, paymentMapper, notificationService);
        ReflectionTestUtils.setField(afterSaleService, "baseMapper", afterSaleMapper);
    }

    @AfterEach
    void tearDown() {
        AuthContext.clear();
    }

    // ---------------------------------------------------------------- 申请售后

    @Test
    @DisplayName("申请售后：已完成且在 15 天内的订单生成 APPLYING 售后单，并通知卖家")
    void apply_shouldCreateApplyingAfterSale() {
        AuthContext.set(1L, "BUYER");
        Order order = order(8L, "COMPLETED", 59800, LocalDateTime.now().minusDays(2));
        when(orderMapper.selectById(8L)).thenReturn(order);
        when(orderItemMapper.selectById(10L)).thenReturn(orderItem(10L, 8L, 2L, 2, 59800));

        AfterSaleCreateDTO dto = new AfterSaleCreateDTO();
        dto.setOrderId(8L);
        dto.setOrderItemId(10L);
        dto.setType("RETURN_REFUND");
        dto.setReason("尺码偏小，申请退货退款");

        AfterSaleCreateVO vo = afterSaleService.apply(dto);

        assertEquals("APPLYING", vo.getStatus());
        assertEquals(Boolean.TRUE, vo.getSellerNotified());

        ArgumentCaptor<AfterSale> captor = ArgumentCaptor.forClass(AfterSale.class);
        verify(afterSaleMapper).insert(captor.capture());
        AfterSale saved = captor.getValue();
        assertEquals("APPLYING", saved.getStatus());
        assertEquals(Long.valueOf(1L), saved.getBuyerId());
        assertEquals(Long.valueOf(2L), saved.getSellerId());
        assertEquals("RETURN_REFUND", saved.getType());
        assertTrue(saved.getDeadline().isAfter(LocalDateTime.now().plusDays(12)));

        verify(notificationService).create(eq(2L), eq("AFTER_SALE_APPLY"), anyString(), contains("退货退款"));
    }

    @Test
    @DisplayName("申请售后：订单不是已完成状态，抛出 42205")
    void apply_whenOrderNotCompleted_throws42205() {
        AuthContext.set(1L, "BUYER");
        when(orderMapper.selectById(8L)).thenReturn(order(8L, "PAID", 59800, LocalDateTime.now().minusDays(1)));
        when(orderItemMapper.selectById(10L)).thenReturn(orderItem(10L, 8L, 2L, 2, 59800));

        AfterSaleCreateDTO dto = new AfterSaleCreateDTO();
        dto.setOrderId(8L);
        dto.setOrderItemId(10L);
        dto.setType("RETURN_REFUND");
        dto.setReason("不想要了");

        BizException ex = assertThrows(BizException.class, () -> afterSaleService.apply(dto));

        assertEquals(42205, ex.getCode());
        verify(afterSaleMapper, never()).insert(any(AfterSale.class));
        verifyNoInteractions(notificationService);
    }

    @Test
    @DisplayName("申请售后：超过 15 天售后期限，留档一条 REJECTED 售后单并抛出 42201")
    void apply_whenOverDeadline_savesRejectedAndThrows42201() {
        AuthContext.set(1L, "BUYER");
        when(orderMapper.selectById(8L)).thenReturn(order(8L, "COMPLETED", 59800, LocalDateTime.now().minusDays(20)));
        when(orderItemMapper.selectById(10L)).thenReturn(orderItem(10L, 8L, 2L, 2, 59800));

        AfterSaleCreateDTO dto = new AfterSaleCreateDTO();
        dto.setOrderId(8L);
        dto.setOrderItemId(10L);
        dto.setType("REFUND_ONLY");
        dto.setReason("用了一段时间有问题");

        BizException ex = assertThrows(BizException.class, () -> afterSaleService.apply(dto));

        assertEquals(42201, ex.getCode());
        ArgumentCaptor<AfterSale> captor = ArgumentCaptor.forClass(AfterSale.class);
        verify(afterSaleMapper).insert(captor.capture());
        assertEquals("REJECTED", captor.getValue().getStatus());
        assertTrue(captor.getValue().getRejectReason().contains("15天"));
        verifyNoInteractions(notificationService);
    }

    // ---------------------------------------------------------------- 卖家同意退货

    @Test
    @DisplayName("卖家同意退货：APPLYING → WAIT_BUYER_SHIP，并把退货地址通知买家")
    void agreeReturn_shouldUpdateStatusAndNotifyBuyer() {
        AuthContext.set(2L, "SELLER");
        AfterSale afterSale = afterSale(6L, "APPLYING");
        when(afterSaleMapper.selectById(6L)).thenReturn(afterSale);

        AgreeReturnVO vo = afterSaleService.agreeReturn(6L, agreeReturnDTO());

        assertEquals("WAIT_BUYER_SHIP", vo.getStatus());
        assertEquals(Boolean.TRUE, vo.getBuyerNotified());
        verify(afterSaleMapper).updateById(afterSale);
        assertEquals("WAIT_BUYER_SHIP", afterSale.getStatus());
        verify(notificationService).create(eq(1L), eq("AFTER_SALE_AGREE"), anyString(), contains("文一西路969号"));
    }

    @Test
    @DisplayName("卖家同意退货：售后单不是 APPLYING 状态，抛出 42206")
    void agreeReturn_whenStatusNotApplying_throws42206() {
        AuthContext.set(2L, "SELLER");
        when(afterSaleMapper.selectById(6L)).thenReturn(afterSale(6L, "REFUNDED"));

        BizException ex = assertThrows(BizException.class,
                () -> afterSaleService.agreeReturn(6L, agreeReturnDTO()));

        assertEquals(42206, ex.getCode());
        verify(afterSaleMapper, never()).updateById(any(AfterSale.class));
        verifyNoInteractions(notificationService);
    }

    // ---------------------------------------------------------------- 买家填写退货物流

    @Test
    @DisplayName("买家寄回：写入退货物流记录，状态 WAIT_BUYER_SHIP → WAIT_SELLER_RECEIVE")
    void shipment_shouldInsertLogisticsAndUpdateStatus() {
        AuthContext.set(1L, "BUYER");
        AfterSale afterSale = afterSale(6L, "WAIT_BUYER_SHIP");
        when(afterSaleMapper.selectById(6L)).thenReturn(afterSale);

        ReturnShipmentDTO dto = new ReturnShipmentDTO();
        dto.setLogisticsCompany("顺丰速运");
        dto.setTrackingNo("SF1234567890123");

        ReturnShipmentVO vo = afterSaleService.shipment(6L, dto);

        assertEquals("WAIT_SELLER_RECEIVE", vo.getStatus());
        assertEquals("SF1234567890123", vo.getTrackingNo());

        ArgumentCaptor<ReturnLogistics> captor = ArgumentCaptor.forClass(ReturnLogistics.class);
        verify(returnLogisticsMapper).insert(captor.capture());
        assertEquals(Long.valueOf(6L), captor.getValue().getAfterSaleId());
        assertEquals("顺丰速运", captor.getValue().getCompany());
        assertEquals("SF1234567890123", captor.getValue().getTrackingNo());
        verify(afterSaleMapper).updateById(afterSale);
        verify(notificationService).create(eq(2L), eq("AFTER_SALE_SHIPPED"), anyString(), contains("SF1234567890123"));
    }

    // ---------------------------------------------------------------- 卖家验货退款

    @Test
    @DisplayName("确认退款：售后单 REFUNDED、订单 REFUNDED、支付单 REFUNDED，库存回增并通知买家")
    void confirmRefund_shouldRefundAndRestoreStock() {
        AuthContext.set(2L, "SELLER");
        AfterSale afterSale = afterSale(8L, "WAIT_SELLER_RECEIVE");
        when(afterSaleMapper.selectById(8L)).thenReturn(afterSale);
        when(orderMapper.selectById(8L)).thenReturn(order(8L, "COMPLETED", 59800, LocalDateTime.now().minusDays(3)));
        when(orderItemMapper.selectById(10L)).thenReturn(orderItem(10L, 8L, 2L, 2, 59800));
        when(orderMapper.markRefunded(8L)).thenReturn(1);
        Sku sku = new Sku();
        sku.setSkuId(2L);
        sku.setProductId(1L);
        when(skuMapper.selectById(2L)).thenReturn(sku);

        ConfirmRefundDTO dto = new ConfirmRefundDTO();
        dto.setInspectResult("PASS");

        ConfirmRefundVO vo = afterSaleService.confirmRefund(8L, dto);

        assertEquals("REFUNDED", vo.getAfterSaleStatus());
        assertEquals("REFUNDED", vo.getOrderStatus());
        assertEquals(Integer.valueOf(59800), vo.getRefundAmount());
        assertEquals(Integer.valueOf(2), vo.getInventoryIncreased());
        assertEquals("REFUNDED", afterSale.getStatus());

        verify(afterSaleMapper).updateById(afterSale);
        verify(orderMapper).markRefunded(8L);
        verify(paymentMapper).update(ArgumentMatchers.<Payment>isNull(), ArgumentMatchers.<Wrapper<Payment>>any());
        verify(skuMapper).addStock(2L, 2);
        verify(productMapper).addStock(1L, 2);
        verify(notificationService).create(eq(1L), eq("REFUND_SUCCESS"), anyString(), contains("598.00"));
    }

    @Test
    @DisplayName("确认退款：验货不通过，售后单改为 REJECTED，不退钱也不回增库存")
    void confirmRefund_whenInspectReject_marksRejected() {
        AuthContext.set(2L, "SELLER");
        AfterSale afterSale = afterSale(8L, "WAIT_SELLER_RECEIVE");
        when(afterSaleMapper.selectById(8L)).thenReturn(afterSale);
        when(orderMapper.selectById(8L)).thenReturn(order(8L, "COMPLETED", 59800, LocalDateTime.now().minusDays(3)));
        when(orderItemMapper.selectById(10L)).thenReturn(orderItem(10L, 8L, 2L, 2, 59800));

        ConfirmRefundDTO dto = new ConfirmRefundDTO();
        dto.setInspectResult("REJECT");

        ConfirmRefundVO vo = afterSaleService.confirmRefund(8L, dto);

        assertEquals("REJECTED", vo.getAfterSaleStatus());
        assertEquals(Integer.valueOf(0), vo.getRefundAmount());
        assertEquals("REJECTED", afterSale.getStatus());
        assertEquals("验货不通过", afterSale.getRejectReason());
        verify(orderMapper, never()).markRefunded(any());
        verify(skuMapper, never()).addStock(anyLong(), anyInt());
        verifyNoInteractions(paymentMapper, productMapper);
        verify(notificationService).create(eq(1L), eq("AFTER_SALE_REJECTED"), anyString(), contains("验货不通过"));
    }

    // ---------------------------------------------------------------- 测试数据构造

    private Order order(Long orderId, String status, int payAmount, LocalDateTime createdAt) {
        Order order = new Order();
        order.setOrderId(orderId);
        order.setOrderNo("XD202612270008");
        order.setBuyerId(1L);
        order.setSellerId(2L);
        order.setStatus(status);
        order.setPayAmount(payAmount);
        order.setCreatedAt(createdAt);
        return order;
    }

    private OrderItem orderItem(Long itemId, Long orderId, Long skuId, int quantity, int amount) {
        OrderItem item = new OrderItem();
        item.setItemId(itemId);
        item.setOrderId(orderId);
        item.setSkuId(skuId);
        item.setQuantity(quantity);
        item.setPrice(amount / quantity);
        item.setAmount(amount);
        return item;
    }

    private AfterSale afterSale(Long afterSaleId, String status) {
        AfterSale afterSale = new AfterSale();
        afterSale.setAfterSaleId(afterSaleId);
        afterSale.setOrderId(8L);
        afterSale.setOrderItemId(10L);
        afterSale.setBuyerId(1L);
        afterSale.setSellerId(2L);
        afterSale.setType("RETURN_REFUND");
        afterSale.setReason("尺码偏小，申请退货退款");
        afterSale.setStatus(status);
        afterSale.setApplyTime(LocalDateTime.now().minusDays(1));
        afterSale.setDeadline(LocalDateTime.now().plusDays(14));
        return afterSale;
    }

    private AgreeReturnDTO agreeReturnDTO() {
        ReturnAddressDTO address = new ReturnAddressDTO();
        address.setReceiver("李老板");
        address.setPhone("13900000002");
        address.setDetail("浙江省杭州市余杭区文一西路969号");
        AgreeReturnDTO dto = new AgreeReturnDTO();
        dto.setReturnAddress(address);
        return dto;
    }
}