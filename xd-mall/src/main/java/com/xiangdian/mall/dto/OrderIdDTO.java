package com.xiangdian.mall.dto;

import lombok.Data;

/**
 * 仅含 orderId 的请求体（释放 / 扣减库存内部接口）
 */
@Data
public class OrderIdDTO {

    private Long orderId;
}
