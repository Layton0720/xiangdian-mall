package com.xiangdian.mall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiangdian.mall.entity.Order;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * t_order 数据访问接口（单表增删改查继承 BaseMapper）
 */
@Mapper
public interface OrderMapper extends BaseMapper<Order> {

    /** 支付成功：仅待支付订单可推进，重复回调影响行数为 0 */
    @Update("UPDATE t_order SET status = 'PAID' "
            + "WHERE order_id = #{orderId} AND status = 'WAIT_PAY'")
    int markPaid(@Param("orderId") Long orderId);

    /** 超时取消：仅待支付且已过支付截止时间的订单 */
    @Update("UPDATE t_order SET status = 'CANCELLED' WHERE order_id = #{orderId} "
            + "AND status = 'WAIT_PAY' AND pay_deadline < NOW()")
    int timeoutCancel(@Param("orderId") Long orderId);

    /** 退款完成：已支付或已完成的订单改为已退款 */
    @Update("UPDATE t_order SET status = 'REFUNDED' WHERE order_id = #{orderId} "
            + "AND status IN ('PAID', 'COMPLETED')")
    int markRefunded(@Param("orderId") Long orderId);

    /** 确认收货：仅已支付订单可推进为已完成 */
    @Update("UPDATE t_order SET status = 'COMPLETED' WHERE order_id = #{orderId} AND status = 'PAID'")
    int markCompleted(@Param("orderId") Long orderId);
}
