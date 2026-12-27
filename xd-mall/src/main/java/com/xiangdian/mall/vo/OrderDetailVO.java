package com.xiangdian.mall.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
public class OrderDetailVO {

    private Long orderId;

    private String orderNo;

    private String status;

    private Integer totalAmount;

    private Integer payAmount;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime payDeadline;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime createdAt;

    /** 收货地址快照 */
    private Map<String, Object> address;

    private List<OrderItemVO> items;

    /** 支付记录，未发起支付时为 null */
    private PaymentVO payment;

    /** 最近的售后单，没有时为 null */
    private AfterSaleBriefVO afterSale;
}
