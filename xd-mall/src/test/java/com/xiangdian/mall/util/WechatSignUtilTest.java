package com.xiangdian.mall.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * WechatSignUtil 单元测试：回调签名与验签（对应实验六 S7 安全改进）。
 */
class WechatSignUtilTest {

    private static final String BODY =
            "{\"outTradeNo\":\"XD202612170007\",\"transactionId\":\"4200002699122700001\",\"tradeState\":\"SUCCESS\",\"amount\":45800}";

    @Test
    @DisplayName("签名：同一原文结果稳定，为 32 位大写十六进制串")
    void sign_shouldBeStable32UpperHex() {
        String sign = WechatSignUtil.sign(BODY);

        assertEquals(32, sign.length());
        assertTrue(sign.matches("[0-9A-F]{32}"));
        assertEquals(sign, WechatSignUtil.sign(BODY));
    }

    @Test
    @DisplayName("验签：正确签名（不区分大小写、首尾空格）通过")
    void verify_validSign_passes() {
        String sign = WechatSignUtil.sign(BODY);

        assertTrue(WechatSignUtil.verify(BODY, sign));
        assertTrue(WechatSignUtil.verify(BODY, sign.toLowerCase()));
        assertTrue(WechatSignUtil.verify(BODY, "  " + sign + " "));
    }

    @Test
    @DisplayName("验签：报文被篡改、签名错误或为空时一律不通过")
    void verify_tamperedOrBlankSign_fails() {
        String sign = WechatSignUtil.sign(BODY);
        String tamperedBody = BODY.replace("45800", "1");

        assertFalse(WechatSignUtil.verify(tamperedBody, sign));
        assertFalse(WechatSignUtil.verify(BODY, "0123456789ABCDEF0123456789ABCDEF"));
        assertFalse(WechatSignUtil.verify(BODY, null));
        assertFalse(WechatSignUtil.verify(BODY, "   "));
        assertFalse(WechatSignUtil.verify(null, sign));
    }
}