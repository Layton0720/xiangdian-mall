package com.xiangdian.mall.dto;

import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 结算预览
 */
@Data
public class OrderPreviewDTO {

    /** 买家ID，不传时取登录用户 */
    private Long buyerId;

    @NotEmpty(message = "请选择要结算的购物车项")
    private List<Long> cartItemIds;

    @NotNull(message = "addressId 不能为空")
    private Long addressId;
}
