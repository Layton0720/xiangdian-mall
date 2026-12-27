package com.xiangdian.mall.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class OrderCreateVO {

    private Long orderId;

    private String orderNo;

    private String status;

    private Integer payAmount;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime payDeadline;

    /** 已下单的购物车项是否已清出购物车 */
    private Boolean cartCleared;

    public OrderCreateVO(Long orderId, String orderNo, String status, Integer payAmount) {
        this.orderId = orderId;
        this.orderNo = orderNo;
        this.status = status;
        this.payAmount = payAmount;
    }
}
