package com.xiangdian.mall.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiangdian.mall.common.Result;
import com.xiangdian.mall.dto.PrepayDTO;
import com.xiangdian.mall.dto.WechatNotifyDTO;
import com.xiangdian.mall.service.PaymentService;
import com.xiangdian.mall.vo.PrepayVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 支付：微信预支付 / 微信支付回调
 */
@Tag(name = "10 支付")
@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;
    private final ObjectMapper objectMapper;

    /** 微信预支付 */
    @Operation(summary = "微信预支付")
    @PostMapping("/wechat/prepay")
    public Result<PrepayVO> prepay(@Valid @RequestBody PrepayDTO dto) {
        return Result.ok(paymentService.prepay(dto.getOrderId()));
    }

    /**
     * 微信支付回调：body 为回调原文 JSON，请求头 X-Wx-Sign 为签名
     * 微信要求应答 {"code":"SUCCESS","message":"OK"}
     */
    @Operation(summary = "微信支付回调")
    @PostMapping("/wechat/notify")
    public Map<String, Object> notify(@RequestBody String rawBody,
                                      @RequestHeader(value = "X-Wx-Sign", required = false) String sign) throws Exception {
        WechatNotifyDTO dto = objectMapper.readValue(rawBody, WechatNotifyDTO.class);
        dto.setRawBody(rawBody);
        dto.setSign(sign);
        String result = paymentService.handleWechatNotify(dto);
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("code", result);
        resp.put("message", "OK");
        return resp;
    }
}
