package com.xiangdian.mall.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 商品审核结果回调（内部接口）
 */
@Data
public class AuditDTO {

    /** APPROVED 通过 / REJECTED 驳回 */
    @NotBlank(message = "auditStatus 不能为空")
    private String auditStatus;

    private String reason;
}
