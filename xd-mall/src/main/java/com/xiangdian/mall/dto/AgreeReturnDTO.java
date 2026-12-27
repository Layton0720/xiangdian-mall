package com.xiangdian.mall.dto;

import lombok.Data;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;

/**
 * 卖家同意退货：带上退货地址
 */
@Data
public class AgreeReturnDTO {

    @Valid
    @NotNull(message = "returnAddress 不能为空")
    private ReturnAddressDTO returnAddress;
}
