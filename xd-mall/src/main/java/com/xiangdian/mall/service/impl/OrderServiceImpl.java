package com.xiangdian.mall.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiangdian.mall.common.AuthContext;
import com.xiangdian.mall.common.BizException;
import com.xiangdian.mall.common.JsonUtil;
import com.xiangdian.mall.common.PageResult;
import com.xiangdian.mall.dto.OrderCreateDTO;
import com.xiangdian.mall.dto.OrderPreviewDTO;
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
import com.xiangdian.mall.service.NotificationService;
import com.xiangdian.mall.service.OrderService;
import com.xiangdian.mall.vo.AfterSaleBriefVO;
import com.xiangdian.mall.vo.OrderCreateVO;
import com.xiangdian.mall.vo.OrderDetailVO;
import com.xiangdian.mall.vo.OrderItemVO;
import com.xiangdian.mall.vo.OrderListVO;
import com.xiangdian.mall.vo.OrderPreviewItemVO;
import com.xiangdian.mall.vo.OrderPreviewVO;
import com.xiangdian.mall.vo.PaymentVO;
import com.xiangdian.mall.vo.TimeoutCancelVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order>
        implements OrderService {

    private final SkuMapper skuMapper;
    private final ProductMapper productMapper;
    private final CartItemMapper cartItemMapper;
    private final CartMapper cartMapper;
    private final OrderItemMapper orderItemMapper;
    private final InventoryLockMapper inventoryLockMapper;
    private final AddressMapper addressMapper;
    private final PaymentMapper paymentMapper;
    private final AfterSaleMapper afterSaleMapper;
    private final NotificationService notificationService;

    /** 不传 buyerId 时取登录用户 */
    private Long resolveBuyer(Long buyerId) {
        if (buyerId != null) {
            return buyerId;
        }
        return AuthContext.requireUserId();
    }

    private Address checkAddress(Long buyerId, Long addressId) {
        Address address = addressMapper.selectById(addressId);
        if (address == null || !address.getUserId().equals(buyerId)) {
            throw new BizException(40406, "收货地址不存在");
        }
        return address;
    }

    /** 校验购物车项：存在、有效、属于当前买家 */
    private List<CartItem> loadCartItems(Long buyerId, List<Long> cartItemIds) {
        if (cartItemIds == null || cartItemIds.isEmpty()) {
            throw new BizException(40000, "请选择要结算的购物车项");
        }
        List<CartItem> items = cartItemMapper.selectBatchIds(cartItemIds);
        if (items.size() != cartItemIds.size()) {
            throw new BizException(40403, "购物车项不存在");
        }
        Cart cart = cartMapper.selectOne(new LambdaQueryWrapper<Cart>().eq(Cart::getUserId, buyerId));
        for (CartItem ci : items) {
            if (cart == null || !cart.getCartId().equals(ci.getCartId()) || !"VALID".equals(ci.getStatus())) {
                throw new BizException(40404, "购物车项无效或不属于当前买家");
            }
        }
        return items;
    }

    private String buildSnapshot(Product product, Sku sku) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("productId", product.getProductId());
        map.put("title", product.getTitle());
        map.put("mainImage", product.getMainImage());
        map.put("specs", JsonUtil.toMap(sku.getSpecs()));
        return JsonUtil.toJson(map);
    }

    private String buildSnapshot(Address address) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("receiver", address.getReceiver());
        map.put("phone", address.getPhone());
        map.put("detail", address.getProvince() + address.getCity() + address.getDistrict() + address.getDetail());
        return JsonUtil.toJson(map);
    }

    @Override
    public OrderPreviewVO preview(OrderPreviewDTO dto) {
        Long buyerId = resolveBuyer(dto.getBuyerId());
        Address address = checkAddress(buyerId, dto.getAddressId());
        List<OrderPreviewItemVO> items = new ArrayList<>();
        int totalAmount = 0;
        for (CartItem ci : loadCartItems(buyerId, dto.getCartItemIds())) {
            Sku sku = skuMapper.selectById(ci.getSkuId());
            Product product = productMapper.selectById(sku.getProductId());
            int available = sku.getAvailableStock() == null ? 0 : sku.getAvailableStock();
            if (available < ci.getQuantity()) {
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("skuId", sku.getSkuId());
                data.put("availableStock", available);
                throw new BizException(40001, "库存不足：" + product.getTitle(), data);
            }
            int amount = sku.getPrice() * ci.getQuantity();
            items.add(new OrderPreviewItemVO(sku.getSkuId(), product.getTitle(), JsonUtil.toMap(sku.getSpecs()),
                    ci.getQuantity(), sku.getPrice(), amount));
            totalAmount += amount;
        }
        Map<String, Object> addr = new LinkedHashMap<>();
        addr.put("addressId", address.getAddressId());
        addr.put("receiver", address.getReceiver());
        addr.put("phone", maskPhone(address.getPhone()));
        addr.put("detail", address.getProvince() + address.getCity() + address.getDistrict() + address.getDetail());
        return new OrderPreviewVO(addr, items, totalAmount, totalAmount, "PASS");
    }

    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderCreateVO createOrder(OrderCreateDTO dto, String idempotencyKey) {
        if (!StringUtils.hasText(idempotencyKey)) {
            throw new BizException(40000, "缺少请求头 Idempotency-Key");
        }
        // 1. 幂等：同一 Idempotency-Key 已下过单，直接返回原订单
        Order exist = lambdaQuery().eq(Order::getIdempotencyKey, idempotencyKey).one();
        if (exist != null) {
            OrderCreateVO vo = new OrderCreateVO(exist.getOrderId(), exist.getOrderNo(),
                    exist.getStatus(), exist.getPayAmount());
            vo.setPayDeadline(exist.getPayDeadline());
            vo.setCartCleared(false);
            return vo;
        }
        Long buyerId = resolveBuyer(dto.getBuyerId());
        Address address = checkAddress(buyerId, dto.getAddressId());
        // 2. 逐个购物车项锁定库存并生成明细，任一规格库存不足则抛异常回滚
        List<OrderItem> items = new ArrayList<>();
        int totalAmount = 0;
        Long sellerId = null;
        for (CartItem ci : loadCartItems(buyerId, dto.getCartItemIds())) {
            Sku sku = skuMapper.selectById(ci.getSkuId());
            Product product = productMapper.selectById(sku.getProductId());
            if (!"ON_SHELF".equals(product.getStatus())) {
                throw new BizException(40002, "商品已下架：" + product.getTitle());
            }
            if (sellerId == null) {
                sellerId = product.getSellerId();
            } else if (!sellerId.equals(product.getSellerId())) {
                throw new BizException(40003, "一次结算只能包含同一卖家的商品");
            }
            if (skuMapper.lockStock(sku.getSkuId(), ci.getQuantity()) == 0) {
                throw new BizException(40001, "库存不足：" + product.getTitle());
            }
            OrderItem item = new OrderItem();
            item.setSkuId(sku.getSkuId());
            item.setProductSnapshot(buildSnapshot(product, sku));   // 商品快照 JSON
            item.setQuantity(ci.getQuantity());
            item.setPrice(sku.getPrice());
            item.setAmount(sku.getPrice() * ci.getQuantity());
            items.add(item);
            totalAmount += item.getAmount();
        }
        // 3. 写订单、明细和库存锁定记录，支付截止时间为下单后 30 分钟
        Order order = new Order();
        order.setOrderNo("XD" + System.currentTimeMillis());
        order.setBuyerId(buyerId);
        order.setSellerId(sellerId);
        order.setTotalAmount(totalAmount);
        order.setPayAmount(totalAmount);
        order.setStatus("WAIT_PAY");
        order.setAddressSnapshot(buildSnapshot(address));
        order.setPayDeadline(LocalDateTime.now().plusMinutes(30));
        order.setIdempotencyKey(idempotencyKey);
        order.setCreatedAt(LocalDateTime.now());
        save(order);
        for (OrderItem item : items) {
            item.setOrderId(order.getOrderId());
            orderItemMapper.insert(item);
            InventoryLock lock = new InventoryLock();
            lock.setOrderId(order.getOrderId());
            lock.setSkuId(item.getSkuId());
            lock.setQuantity(item.getQuantity());
            lock.setStatus("LOCKED");
            lock.setExpireAt(order.getPayDeadline());
            inventoryLockMapper.insert(lock);
        }
        // 4. 购物车项置为已下单
        cartItemMapper.markOrdered(dto.getCartItemIds());
        OrderCreateVO vo = new OrderCreateVO(order.getOrderId(), order.getOrderNo(),
                order.getStatus(), order.getPayAmount());
        vo.setPayDeadline(order.getPayDeadline());
        vo.setCartCleared(true);
        return vo;
    }

    private OrderItemVO toItemVO(OrderItem item) {
        Map<String, Object> snapshot = JsonUtil.toMap(item.getProductSnapshot());
        String title = snapshot == null ? null : (String) snapshot.get("title");
        String mainImage = snapshot == null ? null : (String) snapshot.get("mainImage");
        Map<String, Object> specs = null;
        if (snapshot != null && snapshot.get("specs") instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> m = (Map<String, Object>) snapshot.get("specs");
            specs = m;
        }
        return new OrderItemVO(item.getItemId(), item.getSkuId(), title, specs, mainImage,
                item.getPrice(), item.getQuantity(), item.getAmount());
    }

    @Override
    public OrderDetailVO getDetail(Long orderId) {
        Order order = getById(orderId);
        if (order == null) {
            throw new BizException(40407, "订单不存在");
        }
        Long currentUserId = AuthContext.getUserId();
        if (currentUserId != null && !currentUserId.equals(order.getBuyerId())
                && !currentUserId.equals(order.getSellerId())) {
            throw new BizException(40302, "无权查看该订单");
        }
        List<OrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, orderId)
                .orderByAsc(OrderItem::getItemId));
        List<OrderItemVO> itemVOs = new ArrayList<>();
        for (OrderItem item : items) {
            itemVOs.add(toItemVO(item));
        }
        Payment payment = paymentMapper.selectOne(new LambdaQueryWrapper<Payment>()
                .eq(Payment::getOrderId, orderId)
                .orderByDesc(Payment::getPaymentId)
                .last("LIMIT 1"));
        PaymentVO paymentVO = null;
        if (payment != null) {
            paymentVO = new PaymentVO(payment.getPaymentId(), payment.getChannel(), payment.getStatus(),
                    payment.getTransactionId(), payment.getAmount(), payment.getPaidAt());
        }
        AfterSale afterSale = afterSaleMapper.selectOne(new LambdaQueryWrapper<AfterSale>()
                .eq(AfterSale::getOrderId, orderId)
                .orderByDesc(AfterSale::getAfterSaleId)
                .last("LIMIT 1"));
        AfterSaleBriefVO afterSaleVO = afterSale == null ? null
                : new AfterSaleBriefVO(afterSale.getAfterSaleId(), afterSale.getStatus(),
                afterSale.getType(), afterSale.getReason());
        OrderDetailVO vo = new OrderDetailVO();
        vo.setOrderId(order.getOrderId());
        vo.setOrderNo(order.getOrderNo());
        vo.setStatus(order.getStatus());
        vo.setTotalAmount(order.getTotalAmount());
        vo.setPayAmount(order.getPayAmount());
        vo.setPayDeadline(order.getPayDeadline());
        vo.setCreatedAt(order.getCreatedAt());
        Map<String, Object> address = JsonUtil.toMap(order.getAddressSnapshot());
        vo.setAddress(address);
        vo.setItems(itemVOs);
        vo.setPayment(paymentVO);
        vo.setAfterSale(afterSaleVO);
        return vo;
    }

    @Override
    public PageResult<OrderListVO> pageOrders(Long buyerId, String status, int page, int size) {
        Long buyer = resolveBuyer(buyerId);
        Page<Order> p = page(new Page<>(page, size), new LambdaQueryWrapper<Order>()
                .eq(Order::getBuyerId, buyer)
                .eq(StringUtils.hasText(status), Order::getStatus, status)
                .orderByDesc(Order::getCreatedAt)
                .orderByDesc(Order::getOrderId));
        List<OrderListVO> vos = new ArrayList<>();
        for (Order o : p.getRecords()) {
            vos.add(new OrderListVO(o.getOrderId(), o.getOrderNo(), o.getStatus(), o.getPayAmount(), o.getCreatedAt()));
        }
        return PageResult.of(vos, p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderDetailVO confirmReceipt(Long orderId) {
        Order order = getById(orderId);
        if (order == null) {
            throw new BizException(40407, "订单不存在");
        }
        Long currentUserId = AuthContext.requireUserId();
        if (!currentUserId.equals(order.getBuyerId())) {
            throw new BizException(40302, "无权操作该订单");
        }
        if (baseMapper.markCompleted(orderId) == 0) {
            throw new BizException(42208, "仅已支付订单可确认收货");
        }
        return getDetail(orderId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TimeoutCancelVO timeoutCancel(Long orderId) {
        Order order = getById(orderId);
        if (order == null) {
            throw new BizException(40407, "订单不存在");
        }
        // 仅待支付且已过支付截止时间的订单可取消（条件更新，重复调用影响行数为 0）
        if (baseMapper.timeoutCancel(orderId) == 0) {
            throw new BizException(42202, "订单不满足超时取消条件（非待支付或未到支付截止时间）");
        }
        // 1. 释放锁定库存
        List<InventoryLock> locks = inventoryLockMapper.selectList(new LambdaQueryWrapper<InventoryLock>()
                .eq(InventoryLock::getOrderId, orderId)
                .eq(InventoryLock::getStatus, "LOCKED"));
        for (InventoryLock lock : locks) {
            skuMapper.releaseStock(lock.getSkuId(), lock.getQuantity());
            lock.setStatus("RELEASED");
            inventoryLockMapper.updateById(lock);
        }
        // 2. 关闭待支付的支付单
        paymentMapper.update(null, new LambdaUpdateWrapper<Payment>()
                .eq(Payment::getOrderId, orderId)
                .eq(Payment::getStatus, "INIT")
                .set(Payment::getStatus, "CLOSED"));
        // 3. 购物车项恢复为有效，买家可重新结算
        Cart cart = cartMapper.selectOne(new LambdaQueryWrapper<Cart>().eq(Cart::getUserId, order.getBuyerId()));
        List<Long> skuIds = new ArrayList<>();
        for (OrderItem item : orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, orderId))) {
            skuIds.add(item.getSkuId());
        }
        boolean restored = false;
        if (cart != null && !skuIds.isEmpty()) {
            restored = cartItemMapper.update(null, new LambdaUpdateWrapper<CartItem>()
                    .eq(CartItem::getCartId, cart.getCartId())
                    .eq(CartItem::getStatus, "ORDERED")
                    .in(CartItem::getSkuId, skuIds)
                    .set(CartItem::getStatus, "VALID")) > 0;
        }
        // 4. 推送超时取消通知
        notificationService.create(order.getBuyerId(), "ORDER_TIMEOUT_CANCEL", "订单已超时取消",
                "订单 " + order.getOrderNo() + " 超时未支付已自动取消，库存已释放");
        return new TimeoutCancelVO(orderId, "CANCELLED", !locks.isEmpty(), restored, true);
    }
}
