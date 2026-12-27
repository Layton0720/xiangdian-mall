package com.xiangdian.mall.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AfterSaleCreateVO {

    private Long afterSaleId;

    private String status;

    private Boolean sellerNotified;
}
