package com.xiangdian.mall.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiangdian.mall.common.AuthContext;
import com.xiangdian.mall.common.BizException;
import com.xiangdian.mall.common.JsonUtil;
import com.xiangdian.mall.common.PageResult;
import com.xiangdian.mall.dto.AfterSaleCreateDTO;
import com.xiangdian.mall.dto.AgreeReturnDTO;
import com.xiangdian.mall.dto.ConfirmRefundDTO;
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
import com.xiangdian.mall.service.AfterSaleService;
import com.xiangdian.mall.service.NotificationService;
import com.xiangdian.mall.vo.AfterSaleCreateVO;
import com.xiangdian.mall.vo.AfterSaleDetailVO;
import com.xiangdian.mall.vo.AgreeReturnVO;
import com.xiangdian.mall.vo.ConfirmRefundVO;
import com.xiangdian.mall.vo.OrderBriefVO;
import com.xiangdian.mall.vo.OrderItemVO;
import com.xiangdian.mall.vo.ReturnShipmentVO;
import com.xiangdian.mall.vo.SellerAfterSaleVO;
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
public class AfterSaleServiceImpl extends ServiceImpl<AfterSaleMapper, AfterSale>
        implements AfterSaleService {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final ReturnLogisticsMapper returnLogisticsMapper;
    private final SkuMapper skuMapper;
    private final ProductMapper productMapper;
    private final PaymentMapper paymentMapper;
    private final NotificationService notificationService;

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
    @Transactional(rollbackFor = Exception.class, noRollbackFor = BizException.class)
    public AfterSaleCreateVO apply(AfterSaleCreateDTO dto) {
        Long buyerId = AuthContext.requireUserId();
        Order order = orderMapper.selectById(dto.getOrderId());
        if (order == null) {
            throw new BizException(40407, "订单不存在");
        }
        if (!order.getBuyerId().equals(buyerId)) {
            throw new BizException(40302, "无权操作该订单");
        }
        OrderItem item = orderItemMapper.selectById(dto.getOrderItemId());
        if (item == null || !item.getOrderId().equals(order.getOrderId())) {
            throw new BizException(40409, "订单明细不存在");
        }
        if (!"COMPLETED".equals(order.getStatus())) {
            throw new BizException(42205, "仅已完成订单可申请售后");
        }
        if (!"RETURN_REFUND".equals(dto.getType()) && !"REFUND_ONLY".equals(dto.getType())) {
            throw new BizException(40000, "售后类型只能为 RETURN_REFUND 或 REFUND_ONLY");
        }
        // 售后期限：订单创建（签收）后 15 天
        LocalDateTime deadline = order.getCreatedAt().plusDays(15);
        AfterSale afterSale = new AfterSale();
        afterSale.setOrderId(order.getOrderId());
        afterSale.setOrderItemId(item.getItemId());
        afterSale.setBuyerId(buyerId);
        afterSale.setSellerId(order.getSellerId());
        afterSale.setType(dto.getType());
        afterSale.setReason(dto.getReason());
        if (dto.getEvidenceImages() != null && !dto.getEvidenceImages().isEmpty()) {
            afterSale.setEvidenceImages(JsonUtil.toJson(dto.getEvidenceImages()));
        }
        afterSale.setApplyTime(LocalDateTime.now());
        afterSale.setDeadline(deadline);
        if (LocalDateTime.now().isAfter(deadline)) {
            // 超期：生成驳回的售后单留档，并返回 42201
            afterSale.setStatus("REJECTED");
            afterSale.setRejectReason("订单签收已超过15天，超出平台售后期限");
            save(afterSale);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("status", "REJECTED");
            data.put("rejectReason", afterSale.getRejectReason());
            throw new BizException(42201, "超出平台售后期限", data);
        }
        afterSale.setStatus("APPLYING");
        save(afterSale);
        String typeText = "REFUND_ONLY".equals(dto.getType()) ? "仅退款" : "退货退款";
        notificationService.create(order.getSellerId(), "AFTER_SALE_APPLY", "新的售后申请",
                "订单 " + order.getOrderNo() + " 买家申请" + typeText);
        return new AfterSaleCreateVO(afterSale.getAfterSaleId(), afterSale.getStatus(), true);
    }

    private AfterSale getOwnAfterSale(Long afterSaleId, boolean seller) {
        Long userId = AuthContext.requireUserId();
        AfterSale afterSale = getById(afterSaleId);
        if (afterSale == null) {
            throw new BizException(40410, "售后单不存在");
        }
        Long owner = seller ? afterSale.getSellerId() : afterSale.getBuyerId();
        if (!owner.equals(userId)) {
            throw new BizException(40302, seller ? "无权查看该售后单" : "无权操作该售后单");
        }
        return afterSale;
    }

    @Override
    public PageResult<SellerAfterSaleVO> sellerPage(String status, int page, int size) {
        Long sellerId = AuthContext.requireUserId();
        Page<AfterSale> p = page(new Page<>(page, size), new LambdaQueryWrapper<AfterSale>()
                .eq(AfterSale::getSellerId, sellerId)
                .eq(StringUtils.hasText(status), AfterSale::getStatus, status)
                .orderByDesc(AfterSale::getApplyTime)
                .orderByDesc(AfterSale::getAfterSaleId));
        List<SellerAfterSaleVO> list = new ArrayList<>();
        for (AfterSale a : p.getRecords()) {
            Order o = orderMapper.selectById(a.getOrderId());
            list.add(new SellerAfterSaleVO(a.getAfterSaleId(), a.getOrderId(), o == null ? null : o.getOrderNo(),
                    a.getType(), a.getReason(), a.getStatus(), a.getApplyTime()));
        }
        return PageResult.of(list, p.getTotal(), p.getCurrent(), p.getSize());
    }

    @Override
    public AfterSaleDetailVO sellerDetail(Long afterSaleId) {
        AfterSale afterSale = getOwnAfterSale(afterSaleId, true);
        Order order = orderMapper.selectById(afterSale.getOrderId());
        OrderItem item = orderItemMapper.selectById(afterSale.getOrderItemId());
        AfterSaleDetailVO vo = new AfterSaleDetailVO();
        vo.setAfterSaleId(afterSale.getAfterSaleId());
        vo.setStatus(afterSale.getStatus());
        vo.setType(afterSale.getType());
        vo.setReason(afterSale.getReason());
        vo.setEvidenceImages(JsonUtil.toStringList(afterSale.getEvidenceImages()));
        vo.setApplyTime(afterSale.getApplyTime());
        vo.setDeadline(afterSale.getDeadline());
        vo.setRejectReason(afterSale.getRejectReason());
        if (order != null) {
            vo.setOrder(new OrderBriefVO(order.getOrderId(), order.getOrderNo(), order.getStatus()));
        }
        if (item != null) {
            vo.setItem(toItemVO(item));
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgreeReturnVO agreeReturn(Long afterSaleId, AgreeReturnDTO dto) {
        AfterSale afterSale = getOwnAfterSale(afterSaleId, true);
        if (!"APPLYING".equals(afterSale.getStatus())) {
            throw new BizException(42206, "当前售后单状态不允许同意退货");
        }
        afterSale.setStatus("WAIT_BUYER_SHIP");
        updateById(afterSale);
        // 表结构未单设退货地址字段，退货地址随通知下发给买家
        notificationService.create(afterSale.getBuyerId(), "AFTER_SALE_AGREE", "卖家已同意退货",
                "售后单 " + afterSaleId + " 已同意退货，退货地址：" + dto.getReturnAddress().getReceiver()
                        + " " + dto.getReturnAddress().getPhone() + " " + dto.getReturnAddress().getDetail());
        return new AgreeReturnVO(afterSaleId, afterSale.getStatus(), dto.getReturnAddress(), true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReturnShipmentVO shipment(Long afterSaleId, ReturnShipmentDTO dto) {
        AfterSale afterSale = getOwnAfterSale(afterSaleId, false);
        if (!"WAIT_BUYER_SHIP".equals(afterSale.getStatus())) {
            throw new BizException(42206, "当前售后单状态不允许填写退货物流");
        }
        ReturnLogistics logistics = new ReturnLogistics();
        logistics.setAfterSaleId(afterSaleId);
        logistics.setCompany(dto.getLogisticsCompany());
        logistics.setTrackingNo(dto.getTrackingNo());
        logistics.setShipTime(LocalDateTime.now());
        returnLogisticsMapper.insert(logistics);
        afterSale.setStatus("WAIT_SELLER_RECEIVE");
        updateById(afterSale);
        notificationService.create(afterSale.getSellerId(), "AFTER_SALE_SHIPPED", "买家已寄回商品",
                "售后单 " + afterSaleId + " 买家已寄回，物流：" + dto.getLogisticsCompany() + " " + dto.getTrackingNo());
        return new ReturnShipmentVO(afterSaleId, afterSale.getStatus(), dto.getTrackingNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ConfirmRefundVO confirmRefund(Long afterSaleId, ConfirmRefundDTO dto) {
        AfterSale afterSale = getOwnAfterSale(afterSaleId, true);
        if (!"WAIT_SELLER_RECEIVE".equals(afterSale.getStatus())) {
            throw new BizException(42206, "当前售后单状态不允许确认收货退款");
        }
        Order order = orderMapper.selectById(afterSale.getOrderId());
        OrderItem item = orderItemMapper.selectById(afterSale.getOrderItemId());
        if ("REJECT".equalsIgnoreCase(dto.getInspectResult())) {
            afterSale.setStatus("REJECTED");
            afterSale.setRejectReason("验货不通过");
            updateById(afterSale);
            notificationService.create(afterSale.getBuyerId(), "AFTER_SALE_REJECTED", "售后单被驳回",
                    "售后单 " + afterSaleId + " 验货不通过，已驳回");
            return new ConfirmRefundVO(afterSaleId, "REJECTED", order.getStatus(), 0, 0);
        }
        int refundAmount = dto.getRefundAmount() != null ? dto.getRefundAmount() : item.getAmount();
        if (refundAmount <= 0 || refundAmount > order.getPayAmount()) {
            throw new BizException(40000, "退款金额不正确");
        }
        // 1. 售后单改为退款完成
        afterSale.setStatus("REFUNDED");
        updateById(afterSale);
        // 2. 订单改为已退款（条件更新：仅已支付 / 已完成的订单）
        boolean orderRefunded = orderMapper.markRefunded(order.getOrderId()) > 0;
        // 3. 原支付单改为已退款
        paymentMapper.update(null, new LambdaUpdateWrapper<Payment>()
                .eq(Payment::getOrderId, order.getOrderId())
                .eq(Payment::getStatus, "SUCCESS")
                .set(Payment::getStatus, "REFUNDED"));
        // 4. 库存回增
        int quantity = item.getQuantity();
        skuMapper.addStock(item.getSkuId(), quantity);
        Sku sku = skuMapper.selectById(item.getSkuId());
        if (sku != null) {
            productMapper.addStock(sku.getProductId(), quantity);
        }
        // 5. 通知买家
        String money = String.format("%.2f", refundAmount / 100.0);
        notificationService.create(afterSale.getBuyerId(), "REFUND_SUCCESS", "退款成功",
                "¥" + money + " 已原路退回");
        return new ConfirmRefundVO(afterSaleId, "REFUNDED", orderRefunded ? "REFUNDED" : order.getStatus(),
                refundAmount, quantity);
    }
}
