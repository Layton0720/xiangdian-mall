package com.xiangdian.mall.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 卖家售后列表项
 */
@Data
@AllArgsConstructor
public class SellerAfterSaleVO {

    private Long afterSaleId;

    private Long orderId;

    private String orderNo;

    private String type;

    private String reason;

    private String status;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime applyTime;
}
