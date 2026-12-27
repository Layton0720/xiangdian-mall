package com.xiangdian.mall.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 申请退货退款
 */
@Data
public class AfterSaleCreateDTO {

    @NotNull(message = "orderId 不能为空")
    private Long orderId;

    @NotNull(message = "orderItemId 不能为空")
    private Long orderItemId;

    /** REFUND_ONLY 仅退款 / RETURN_REFUND 退货退款 */
    @NotBlank(message = "售后类型不能为空")
    private String type;

    @NotBlank(message = "申请原因不能为空")
    private String reason;

    /** 凭证图片 URL 列表 */
    private List<String> evidenceImages;
}
