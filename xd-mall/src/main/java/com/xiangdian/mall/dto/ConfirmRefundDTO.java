package com.xiangdian.mall.dto;

import lombok.Data;

/**
 * 卖家确认收货并退款：inspectResult=PASS 退款，REJECT 验货不通过
 */
@Data
public class ConfirmRefundDTO {

    private String inspectResult;

    private Integer refundAmount;
}
