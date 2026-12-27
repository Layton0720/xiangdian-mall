package com.xiangdian.mall.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 新增收货地址
 */
@Data
public class AddressDTO {

    @NotBlank(message = "收件人不能为空")
    private String receiver;

    @NotBlank(message = "手机号不能为空")
    private String phone;

    @NotBlank(message = "省不能为空")
    private String province;

    @NotBlank(message = "市不能为空")
    private String city;

    @NotBlank(message = "区/县不能为空")
    private String district;

    @NotBlank(message = "详细地址不能为空")
    private String detail;

    /** 是否默认：1 是 0 否 */
    private Integer isDefault;
}
