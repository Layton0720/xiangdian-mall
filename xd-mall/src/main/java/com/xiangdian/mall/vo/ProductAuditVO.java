package com.xiangdian.mall.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ProductAuditVO {

    private Long productId;

    private String auditStatus;

    private String status;

    private String reason;
}
