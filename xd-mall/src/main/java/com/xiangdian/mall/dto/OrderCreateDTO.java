package com.xiangdian.mall.dto;

import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 提交订单（请求头 Idempotency-Key 做幂等）
 */
@Data
public class OrderCreateDTO {

    /** 买家ID，不传时取登录用户 */
    private Long buyerId;

    @NotNull(message = "addressId 不能为空")
    private Long addressId;

    @NotEmpty(message = "请选择要结算的购物车项")
    private List<Long> cartItemIds;

    /** 买家备注（当前表结构未落库，仅接收） */
    private String remark;
}
