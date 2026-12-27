package com.xiangdian.mall.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ReturnShipmentVO {

    private Long afterSaleId;

    private String status;

    private String trackingNo;
}
