package com.xiangdian.mall.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiangdian.mall.common.PageResult;
import com.xiangdian.mall.dto.OrderCreateDTO;
import com.xiangdian.mall.dto.OrderPreviewDTO;
import com.xiangdian.mall.entity.Order;
import com.xiangdian.mall.vo.OrderCreateVO;
import com.xiangdian.mall.vo.OrderDetailVO;
import com.xiangdian.mall.vo.OrderListVO;
import com.xiangdian.mall.vo.OrderPreviewVO;
import com.xiangdian.mall.vo.TimeoutCancelVO;

public interface OrderService extends IService<Order> {

    /** 结算预览 */
    OrderPreviewVO preview(OrderPreviewDTO dto);

    /** 提交订单（Idempotency-Key 幂等） */
    OrderCreateVO createOrder(OrderCreateDTO dto, String idempotencyKey);

    /** 订单详情 */
    OrderDetailVO getDetail(Long orderId);

    /** 买家订单列表：按状态分页 */
    PageResult<OrderListVO> pageOrders(Long buyerId, String status, int page, int size);

    /** 确认收货：已支付订单推进为已完成，之后可申请售后 */
    OrderDetailVO confirmReceipt(Long orderId);

    /** 超时未支付订单取消：释放库存、关闭支付单、恢复购物车项、推送通知 */
    TimeoutCancelVO timeoutCancel(Long orderId);
}
