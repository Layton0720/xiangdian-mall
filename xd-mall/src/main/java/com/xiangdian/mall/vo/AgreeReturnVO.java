package com.xiangdian.mall.vo;

import com.xiangdian.mall.dto.ReturnAddressDTO;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AgreeReturnVO {

    private Long afterSaleId;

    private String status;

    private ReturnAddressDTO returnAddress;

    private Boolean buyerNotified;
}
