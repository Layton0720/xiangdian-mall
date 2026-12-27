package com.xiangdian.mall.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 微信预支付
 */
@Data
public class PrepayDTO {

    @NotNull(message = "orderId 不能为空")
    private Long orderId;
}
