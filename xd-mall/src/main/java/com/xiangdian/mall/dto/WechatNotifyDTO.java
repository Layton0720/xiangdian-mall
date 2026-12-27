package com.xiangdian.mall.dto;

import lombok.Data;

/**
 * 微信支付回调：outTradeNo 为商户订单号，sign 为请求头 X-Wx-Sign，rawBody 为回调原文
 */
@Data
public class WechatNotifyDTO {

    private String outTradeNo;

    private String transactionId;

    private String tradeState;

    private Integer amount;

    private String callbackTime;

    /** 回调原文（验签与对账留证） */
    private String rawBody;

    /** 回调签名（请求头 X-Wx-Sign） */
    private String sign;
}
