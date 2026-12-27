package com.xiangdian.mall.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class AfterSaleDetailVO {

    private Long afterSaleId;

    private String status;

    private String type;

    private String reason;

    private List<String> evidenceImages;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime applyTime;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime deadline;

    private String rejectReason;

    private OrderBriefVO order;

    private OrderItemVO item;
}
