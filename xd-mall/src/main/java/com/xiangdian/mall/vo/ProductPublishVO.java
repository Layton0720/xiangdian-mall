package com.xiangdian.mall.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ProductPublishVO {

    private Long productId;

    private String status;

    private String auditStatus;
}
