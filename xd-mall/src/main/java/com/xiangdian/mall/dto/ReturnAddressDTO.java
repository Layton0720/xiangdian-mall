package com.xiangdian.mall.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 卖家退货地址
 */
@Data
public class ReturnAddressDTO {

    @NotBlank(message = "退货收件人不能为空")
    private String receiver;

    @NotBlank(message = "退货联系电话不能为空")
    private String phone;

    @NotBlank(message = "退货地址不能为空")
    private String detail;
}
