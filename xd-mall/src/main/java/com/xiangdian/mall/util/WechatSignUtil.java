package com.xiangdian.mall.util;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * 微信支付回调验签工具（对应实验六 S7 改进、实验八 PaymentServiceImpl 里的 WechatSignUtil.verify）
 * 演示规则：sign = MD5(回调原文 + "&key=" + 商户密钥) 的大写十六进制串
 */
@Component
public class WechatSignUtil {

    @Value("${xd.wechat.notify-key:xd_mall_wechat_notify_key_2026}")
    private String notifyKey;

    private static String key = "xd_mall_wechat_notify_key_2026";

    @PostConstruct
    public void init() {
        key = notifyKey;
    }

    public static String sign(String rawBody) {
        return md5(rawBody + "&key=" + key);
    }

    public static boolean verify(String rawBody, String sign) {
        if (rawBody == null || sign == null || sign.trim().isEmpty()) {
            return false;
        }
        return sign(rawBody).equalsIgnoreCase(sign.trim());
    }

    private static String md5(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] bytes = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                String hex = Integer.toHexString(b & 0xFF).toUpperCase();
                if (hex.length() == 1) {
                    sb.append('0');
                }
                sb.append(hex);
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("MD5 计算失败", e);
        }
    }
}
