package com.xiangdian.mall.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class OrderBriefVO {

    private Long orderId;

    private String orderNo;

    private String status;
}
