package com.xiangdian.mall.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 买家填写退货物流
 */
@Data
public class ReturnShipmentDTO {

    @NotBlank(message = "物流公司不能为空")
    private String logisticsCompany;

    @NotBlank(message = "物流单号不能为空")
    private String trackingNo;
}
