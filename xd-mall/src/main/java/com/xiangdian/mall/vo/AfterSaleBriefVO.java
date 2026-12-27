package com.xiangdian.mall.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AfterSaleBriefVO {

    private Long afterSaleId;

    private String status;

    private String type;

    private String reason;
}
