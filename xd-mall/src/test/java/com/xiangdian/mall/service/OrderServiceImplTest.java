package com.xiangdian.mall.service;

import com.xiangdian.mall.common.AuthContext;
import com.xiangdian.mall.common.BizException;
import com.xiangdian.mall.dto.OrderCreateDTO;
import com.xiangdian.mall.entity.Address;
import com.xiangdian.mall.entity.AfterSale;
import com.xiangdian.mall.entity.Cart;
import com.xiangdian.mall.entity.CartItem;
import com.xiangdian.mall.entity.InventoryLock;
import com.xiangdian.mall.entity.Order;
import com.xiangdian.mall.entity.OrderItem;
import com.xiangdian.mall.entity.Payment;
import com.xiangdian.mall.entity.Product;
import com.xiangdian.mall.entity.Sku;
import com.xiangdian.mall.mapper.AddressMapper;
import com.xiangdian.mall.mapper.AfterSaleMapper;
import com.xiangdian.mall.mapper.CartItemMapper;
import com.xiangdian.mall.mapper.CartMapper;
import com.xiangdian.mall.mapper.InventoryLockMapper;
import com.xiangdian.mall.mapper.OrderItemMapper;
import com.xiangdian.mall.mapper.OrderMapper;
import com.xiangdian.mall.mapper.PaymentMapper;
import com.xiangdian.mall.mapper.ProductMapper;
import com.xiangdian.mall.mapper.SkuMapper;
import com.xiangdian.mall.service.impl.OrderServiceImpl;
import com.xiangdian.mall.support.MybatisPlusTestSupport;
import com.xiangdian.mall.vo.OrderCreateVO;
import com.xiangdian.mall.vo.OrderDetailVO;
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
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * OrderServiceImpl 单元测试（Mockito 模拟全部 Mapper，不连接数据库）。
 * 覆盖核心流程：创建订单（幂等、锁库存、写明细/锁定记录）、确认收货（权限、状态校验）。
 */
@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock
    private OrderMapper orderMapper;
    @Mock
    private SkuMapper skuMapper;
    @Mock
    private ProductMapper productMapper;
    @Mock
    private CartItemMapper cartItemMapper;
    @Mock
    private CartMapper cartMapper;
    @Mock
    private OrderItemMapper orderItemMapper;
    @Mock
    private InventoryLockMapper inventoryLockMapper;
    @Mock
    private AddressMapper addressMapper;
    @Mock
    private PaymentMapper paymentMapper;
    @Mock
    private AfterSaleMapper afterSaleMapper;
    @Mock
    private NotificationService notificationService;

    private OrderServiceImpl orderService;

    @BeforeAll
    static void initTableInfo() {
        MybatisPlusTestSupport.initTableInfo(Order.class, OrderItem.class, Cart.class, CartItem.class,
                InventoryLock.class, Address.class, Payment.class, AfterSale.class);
    }

    @BeforeEach
    void setUp() {
        AuthContext.clear();
        orderService = new OrderServiceImpl(skuMapper, productMapper, cartItemMapper, cartMapper,
                orderItemMapper, inventoryLockMapper, addressMapper, paymentMapper, afterSaleMapper,
                notificationService);
        // ServiceImpl 的 baseMapper 由 @Autowired 注入，单元测试里手动设置成 mock
        ReflectionTestUtils.setField(orderService, "baseMapper", orderMapper);
    }

    @AfterEach
    void tearDown() {
        AuthContext.clear();
    }

    // ---------------------------------------------------------------- 创建订单

    @Test
    @DisplayName("创建订单：正常下单，锁定库存并写入订单、明细和锁定记录")
    void createOrder_shouldLockStockAndSaveOrder() {
        AuthContext.set(1L, "BUYER");
        when(orderMapper.selectOne(any())).thenReturn(null);
        when(addressMapper.selectById(1L)).thenReturn(address(1L, 1L));

        CartItem item1 = cartItem(1L, 1L, 1L, 1);
        CartItem item2 = cartItem(2L, 1L, 6L, 1);
        when(cartItemMapper.selectBatchIds(anyList())).thenReturn(Arrays.asList(item1, item2));
        when(cartMapper.selectOne(any())).thenReturn(cart(1L, 1L));

        when(skuMapper.selectById(1L)).thenReturn(sku(1L, 1L, 29900, 20));
        when(skuMapper.selectById(6L)).thenReturn(sku(6L, 3L, 15900, 30));
        when(productMapper.selectById(1L)).thenReturn(product(1L, 2L, "秋季长袖连衣裙", "ON_SHELF"));
        when(productMapper.selectById(3L)).thenReturn(product(3L, 2L, "针织开衫", "ON_SHELF"));
        when(skuMapper.lockStock(1L, 1)).thenReturn(1);
        when(skuMapper.lockStock(6L, 1)).thenReturn(1);

        OrderCreateDTO dto = new OrderCreateDTO();
        dto.setAddressId(1L);
        dto.setCartItemIds(Arrays.asList(1L, 2L));

        OrderCreateVO vo = orderService.createOrder(dto, "order-key-001");

        // 订单主表：待支付，金额 = 29900 + 15900
        ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);
        verify(orderMapper).insert(orderCaptor.capture());
        Order savedOrder = orderCaptor.getValue();
        assertEquals("WAIT_PAY", savedOrder.getStatus());
        assertEquals(Long.valueOf(1L), savedOrder.getBuyerId());
        assertEquals(Long.valueOf(2L), savedOrder.getSellerId());
        assertEquals(Integer.valueOf(45800), savedOrder.getTotalAmount());
        assertEquals(Integer.valueOf(45800), savedOrder.getPayAmount());
        assertEquals("order-key-001", savedOrder.getIdempotencyKey());
        assertNotNull(savedOrder.getPayDeadline());
        assertTrue(savedOrder.getPayDeadline().isAfter(LocalDateTime.now().plusMinutes(20)));

        // 返回值
        assertEquals("WAIT_PAY", vo.getStatus());
        assertEquals(Integer.valueOf(45800), vo.getPayAmount());
        assertEquals(Boolean.TRUE, vo.getCartCleared());

        // 两个规格分别锁库存，生成两条库存锁定记录
        verify(skuMapper).lockStock(1L, 1);
        verify(skuMapper).lockStock(6L, 1);
        ArgumentCaptor<InventoryLock> lockCaptor = ArgumentCaptor.forClass(InventoryLock.class);
        verify(inventoryLockMapper, times(2)).insert(lockCaptor.capture());
        List<InventoryLock> locks = lockCaptor.getAllValues();
        assertEquals("LOCKED", locks.get(0).getStatus());
        assertEquals(Long.valueOf(1L), locks.get(0).getSkuId());
        assertEquals("LOCKED", locks.get(1).getStatus());
        assertEquals(Long.valueOf(6L), locks.get(1).getSkuId());

        // 订单明细与购物车状态
        verify(orderItemMapper, times(2)).insert(any(OrderItem.class));
        verify(cartItemMapper).markOrdered(Arrays.asList(1L, 2L));
    }

    @Test
    @DisplayName("创建订单：同一 Idempotency-Key 重复提交，直接返回原订单，不再锁库存")
    void createOrder_sameIdempotencyKey_returnsExistingOrder() {
        Order exist = new Order();
        exist.setOrderId(88L);
        exist.setOrderNo("XD2026122700088");
        exist.setStatus("WAIT_PAY");
        exist.setPayAmount(45800);
        exist.setPayDeadline(LocalDateTime.now().plusMinutes(20));
        when(orderMapper.selectOne(any())).thenReturn(exist);

        OrderCreateDTO dto = new OrderCreateDTO();
        dto.setAddressId(1L);
        dto.setCartItemIds(Collections.singletonList(1L));

        OrderCreateVO vo = orderService.createOrder(dto, "order-key-001");

        assertEquals(Long.valueOf(88L), vo.getOrderId());
        assertEquals("XD2026122700088", vo.getOrderNo());
        assertEquals("WAIT_PAY", vo.getStatus());
        assertEquals(Integer.valueOf(45800), vo.getPayAmount());
        assertEquals(Boolean.FALSE, vo.getCartCleared());

        verify(orderMapper, never()).insert(any(Order.class));
        verifyNoInteractions(skuMapper, cartItemMapper, addressMapper, inventoryLockMapper);
    }

    @Test
    @DisplayName("创建订单：规格库存不足时抛出 40001，不写订单也不写锁定记录")
    void createOrder_stockNotEnough_throwsBizException() {
        AuthContext.set(1L, "BUYER");
        when(orderMapper.selectOne(any())).thenReturn(null);
        when(addressMapper.selectById(1L)).thenReturn(address(1L, 1L));
        when(cartItemMapper.selectBatchIds(anyList())).thenReturn(Collections.singletonList(cartItem(1L, 1L, 1L, 1)));
        when(cartMapper.selectOne(any())).thenReturn(cart(1L, 1L));
        when(skuMapper.selectById(1L)).thenReturn(sku(1L, 1L, 29900, 0));
        when(productMapper.selectById(1L)).thenReturn(product(1L, 2L, "秋季长袖连衣裙", "ON_SHELF"));
        when(skuMapper.lockStock(1L, 1)).thenReturn(0);

        OrderCreateDTO dto = new OrderCreateDTO();
        dto.setAddressId(1L);
        dto.setCartItemIds(Collections.singletonList(1L));

        BizException ex = assertThrows(BizException.class, () -> orderService.createOrder(dto, "order-key-002"));

        assertEquals(40001, ex.getCode());
        assertTrue(ex.getMessage().contains("库存不足"));
        verify(orderMapper, never()).insert(any(Order.class));
        verify(inventoryLockMapper, never()).insert(any(InventoryLock.class));
        verify(cartItemMapper, never()).markOrdered(anyList());
    }

    @Test
    @DisplayName("创建订单：缺少 Idempotency-Key 时直接抛出 40000")
    void createOrder_withoutIdempotencyKey_throwsBizException() {
        OrderCreateDTO dto = new OrderCreateDTO();
        dto.setAddressId(1L);
        dto.setCartItemIds(Collections.singletonList(1L));

        BizException ex = assertThrows(BizException.class, () -> orderService.createOrder(dto, " "));

        assertEquals(40000, ex.getCode());
        verifyNoInteractions(orderMapper, skuMapper, cartItemMapper);
    }

    // ---------------------------------------------------------------- 确认收货

    @Test
    @DisplayName("确认收货：已支付订单推进为已完成")
    void confirmReceipt_shouldMarkCompleted() {
        AuthContext.set(1L, "BUYER");
        Order order = new Order();
        order.setOrderId(7L);
        order.setOrderNo("XD202612170007");
        order.setBuyerId(1L);
        order.setSellerId(2L);
        order.setStatus("PAID");
        order.setPayAmount(45800);
        when(orderMapper.selectById(7L)).thenReturn(order);
        when(orderMapper.markCompleted(7L)).thenReturn(1);

        OrderDetailVO vo = orderService.confirmReceipt(7L);

        verify(orderMapper).markCompleted(7L);
        assertEquals(Long.valueOf(7L), vo.getOrderId());
        assertNotNull(vo.getItems());
        assertEquals("PAID", vo.getStatus());
    }

    @Test
    @DisplayName("确认收货：非买家本人操作，抛出 40302")
    void confirmReceipt_notBuyer_throws40302() {
        AuthContext.set(3L, "BUYER");
        Order order = new Order();
        order.setOrderId(7L);
        order.setBuyerId(1L);
        order.setStatus("PAID");
        when(orderMapper.selectById(7L)).thenReturn(order);

        BizException ex = assertThrows(BizException.class, () -> orderService.confirmReceipt(7L));

        assertEquals(40302, ex.getCode());
        verify(orderMapper, never()).markCompleted(any());
    }

    @Test
    @DisplayName("确认收货：订单不是已支付状态（条件更新影响 0 行），抛出 42208")
    void confirmReceipt_notPaid_throws42208() {
        AuthContext.set(1L, "BUYER");
        Order order = new Order();
        order.setOrderId(7L);
        order.setBuyerId(1L);
        order.setStatus("WAIT_PAY");
        when(orderMapper.selectById(7L)).thenReturn(order);
        when(orderMapper.markCompleted(7L)).thenReturn(0);

        BizException ex = assertThrows(BizException.class, () -> orderService.confirmReceipt(7L));

        assertEquals(42208, ex.getCode());
    }

    // ---------------------------------------------------------------- 测试数据构造

    private Address address(Long addressId, Long userId) {
        Address address = new Address();
        address.setAddressId(addressId);
        address.setUserId(userId);
        address.setReceiver("张女士");
        address.setPhone("13800000001");
        address.setProvince("河南省");
        address.setCity("开封市");
        address.setDistrict("龙亭区");
        address.setDetail("明伦街85号");
        return address;
    }

    private Cart cart(Long cartId, Long userId) {
        Cart cart = new Cart();
        cart.setCartId(cartId);
        cart.setUserId(userId);
        return cart;
    }

    private CartItem cartItem(Long cartItemId, Long cartId, Long skuId, Integer quantity) {
        CartItem item = new CartItem();
        item.setCartItemId(cartItemId);
        item.setCartId(cartId);
        item.setSkuId(skuId);
        item.setQuantity(quantity);
        item.setSelected(1);
        item.setStatus("VALID");
        return item;
    }

    private Sku sku(Long skuId, Long productId, Integer price, Integer availableStock) {
        Sku sku = new Sku();
        sku.setSkuId(skuId);
        sku.setProductId(productId);
        sku.setPrice(price);
        sku.setAvailableStock(availableStock);
        sku.setLockedStock(0);
        sku.setSpecs("{\"颜色\":\"米白色\",\"尺码\":\"M\"}");
        sku.setStatus(1);
        return sku;
    }

    private Product product(Long productId, Long sellerId, String title, String status) {
        Product product = new Product();
        product.setProductId(productId);
        product.setSellerId(sellerId);
        product.setTitle(title);
        product.setMainImage("/img/p" + productId + "-main.jpg");
        product.setStatus(status);
        return product;
    }
}