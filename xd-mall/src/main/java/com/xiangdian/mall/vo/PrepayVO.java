package com.xiangdian.mall.vo;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class PrepayVO {

    private String prepayId;

    private String timeStamp;

    private String nonceStr;

    @JsonProperty("package")
    private String packageValue;

    private String signType;

    private String paySign;
}
