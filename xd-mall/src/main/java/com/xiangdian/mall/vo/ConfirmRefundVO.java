package com.xiangdian.mall.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ConfirmRefundVO {

    private Long afterSaleId;

    private String afterSaleStatus;

    private String orderStatus;

    private Integer refundAmount;

    private Integer inventoryIncreased;
}
