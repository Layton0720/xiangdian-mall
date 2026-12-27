package com.xiangdian.mall.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiangdian.mall.util.WechatSignUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 核心业务流程集成测试：下单 → 支付回调 → 确认收货 → 退货退款。
 * 启动完整的 Spring 容器，请求依次经过 Controller → Service → Mapper → MySQL(xd_mall_test)，
 * 覆盖四层完整链路；测试类上的 @Transactional 会在每个用例结束后回滚，不污染测试库数据。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MallOrderFlowIntegrationTest {

    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("全链路：买家加购下单 → 微信支付回调 → 确认收货 → 申请退货退款 → 卖家同意/买家寄回/卖家退款")
    void orderPayReceiveAndRefund_fullFlow() throws Exception {
        // 记录测试前的商品总库存，最后核对退货入库后的增量
        int totalStockBefore = queryInt("select total_stock from t_product where product_id = 1");
        int skuStockBefore = queryInt("select available_stock from t_sku where sku_id = 2");

        // 1. 买家登录（张女士，13800000001）
        String buyerToken = login("13800000001", "xd-token-1", "BUYER");

        // 2. 加入购物车：SKU 2（米白色 L）× 2 件
        MvcResult addRes = mockMvc.perform(post("/cart/items")
                        .header("Authorization", buyerToken)
                        .contentType(JSON)
                        .content("{\"skuId\":2,\"quantity\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.skuId").value(2))
                .andExpect(jsonPath("$.data.quantity").value(2))
                .andExpect(jsonPath("$.data.stockStatus").value("ENOUGH"))
                .andReturn();
        long cartItemId = dataOf(addRes).path("cartItemId").asLong();
        assertTrue(cartItemId > 0);

        // 3. 订单预览：金额 29900 × 2 = 59800，手机号脱敏
        mockMvc.perform(post("/orders/preview")
                        .header("Authorization", buyerToken)
                        .contentType(JSON)
                        .content("{\"addressId\":1,\"cartItemIds\":[" + cartItemId + "]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.payAmount").value(59800))
                .andExpect(jsonPath("$.data.stockCheck").value("PASS"))
                .andExpect(jsonPath("$.data.address.phone").value("138****0001"))
                .andExpect(jsonPath("$.data.items[0].skuId").value(2))
                .andExpect(jsonPath("$.data.items[0].amount").value(59800));

        // 4. 提交订单：带 Idempotency-Key，库存锁定 2 件
        String createBody = "{\"addressId\":1,\"cartItemIds\":[" + cartItemId + "],\"remark\":\"工作日送达\"}";
        MvcResult createRes = mockMvc.perform(post("/orders")
                        .header("Authorization", buyerToken)
                        .header("Idempotency-Key", "it-order-flow-001")
                        .contentType(JSON)
                        .content(createBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("WAIT_PAY"))
                .andExpect(jsonPath("$.data.payAmount").value(59800))
                .andExpect(jsonPath("$.data.cartCleared").value(true))
                .andReturn();
        JsonNode orderData = dataOf(createRes);
        long orderId = orderData.path("orderId").asLong();
        String orderNo = orderData.path("orderNo").asText();
        assertTrue(orderId > 0);
        assertTrue(orderNo.startsWith("XD"));

        // 落库校验：订单、库存、购物车项、库存锁定记录
        assertEquals("WAIT_PAY", queryString("select status from t_order where order_id = ?", orderId));
        assertEquals(skuStockBefore - 2, queryInt("select available_stock from t_sku where sku_id = 2"));
        assertEquals(2, queryInt("select locked_stock from t_sku where sku_id = 2"));
        assertEquals("ORDERED", queryString("select status from t_cart_item where cart_item_id = ?", cartItemId));
        assertEquals(1, queryInt("select count(*) from t_inventory_lock where order_id = ? and status = 'LOCKED'", orderId));

        // 5. 相同 Idempotency-Key 重复提交：返回同一订单，不会重复扣库存
        mockMvc.perform(post("/orders")
                        .header("Authorization", buyerToken)
                        .header("Idempotency-Key", "it-order-flow-001")
                        .contentType(JSON)
                        .content(createBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.orderId").value(orderId))
                .andExpect(jsonPath("$.data.cartCleared").value(false));
        assertEquals(1, queryInt("select count(*) from t_order where idempotency_key = 'it-order-flow-001'"));
        assertEquals(1, queryInt("select count(*) from t_order_item where order_id = ?", orderId));

        // 6. 微信预支付：返回演示用预支付参数
        mockMvc.perform(post("/payments/wechat/prepay")
                        .header("Authorization", buyerToken)
                        .contentType(JSON)
                        .content("{\"orderId\":" + orderId + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.prepayId").value("wx_prepay_" + orderNo))
                .andExpect(jsonPath("$.data.package").value("prepay_id=wx_prepay_" + orderNo))
                .andExpect(jsonPath("$.data.signType").value("RSA"));

        // 7. 微信支付回调：按约定规则签名，订单 PAID，锁定库存转为已扣减
        String transactionId = "4200002699122700001";
        Map<String, Object> notifyBody = new LinkedHashMap<>();
        notifyBody.put("outTradeNo", orderNo);
        notifyBody.put("transactionId", transactionId);
        notifyBody.put("tradeState", "SUCCESS");
        notifyBody.put("amount", 59800);
        notifyBody.put("callbackTime", "2026-12-27 10:30:00");
        String rawBody = objectMapper.writeValueAsString(notifyBody);
        mockMvc.perform(post("/payments/wechat/notify")
                        .contentType(JSON)
                        .header("X-Wx-Sign", WechatSignUtil.sign(rawBody))
                        .content(rawBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.message").value("OK"));

        assertEquals("PAID", queryString("select status from t_order where order_id = ?", orderId));
        assertEquals("SUCCESS", queryString("select status from t_payment where order_id = ?", orderId));
        assertEquals(transactionId, queryString("select transaction_id from t_payment where order_id = ?", orderId));
        assertEquals(0, queryInt("select locked_stock from t_sku where sku_id = 2"));
        assertEquals("DEDUCTED", queryString("select status from t_inventory_lock where order_id = ?", orderId));
        assertEquals(1, queryInt("select count(*) from t_notification where user_id = 1 and type = 'PAY_SUCCESS' and content like ?", "%" + orderNo + "%"));

        // 8. 订单详情：接口返回支付信息与明细
        MvcResult detailRes = mockMvc.perform(get("/orders/" + orderId)
                        .header("Authorization", buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("PAID"))
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].skuId").value(2))
                .andExpect(jsonPath("$.data.items[0].title").value("秋季长袖连衣裙"))
                .andExpect(jsonPath("$.data.payment.status").value("SUCCESS"))
                .andReturn();
        long orderItemId = dataOf(detailRes).path("items").get(0).path("itemId").asLong();
        assertTrue(orderItemId > 0);

        // 9. 买家确认收货：PAID → COMPLETED
        mockMvc.perform(post("/orders/" + orderId + "/confirm")
                        .header("Authorization", buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));
        assertEquals("COMPLETED", queryString("select status from t_order where order_id = ?", orderId));

        // 10. 买家申请售后（退货退款）：生成 APPLYING 售后单
        MvcResult applyRes = mockMvc.perform(post("/after-sales")
                        .header("Authorization", buyerToken)
                        .contentType(JSON)
                        .content("{\"orderId\":" + orderId + ",\"orderItemId\":" + orderItemId
                                + ",\"type\":\"RETURN_REFUND\",\"reason\":\"尺码偏小，申请退货退款\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("APPLYING"))
                .andExpect(jsonPath("$.data.sellerNotified").value(true))
                .andReturn();
        long afterSaleId = dataOf(applyRes).path("afterSaleId").asLong();
        assertTrue(afterSaleId > 0);
        assertEquals("APPLYING", queryString("select status from t_after_sale where after_sale_id = ?", afterSaleId));

        // 11. 卖家登录（李老板，13900000002）
        String sellerToken = login("13900000002", "xd-token-2", "SELLER");

        // 12. 卖家同意退货：APPLYING → WAIT_BUYER_SHIP
        mockMvc.perform(post("/seller/after-sales/" + afterSaleId + "/agree-return")
                        .header("Authorization", sellerToken)
                        .contentType(JSON)
                        .content("{\"returnAddress\":{\"receiver\":\"李老板\",\"phone\":\"13900000002\","
                                + "\"detail\":\"浙江省杭州市余杭区文一西路969号\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("WAIT_BUYER_SHIP"))
                .andExpect(jsonPath("$.data.buyerNotified").value(true));
        assertEquals("WAIT_BUYER_SHIP", queryString("select status from t_after_sale where after_sale_id = ?", afterSaleId));

        // 13. 买家填写退货物流：WAIT_BUYER_SHIP → WAIT_SELLER_RECEIVE
        mockMvc.perform(post("/after-sales/" + afterSaleId + "/return-shipment")
                        .header("Authorization", buyerToken)
                        .contentType(JSON)
                        .content("{\"logisticsCompany\":\"顺丰速运\",\"trackingNo\":\"SF1234567890123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("WAIT_SELLER_RECEIVE"))
                .andExpect(jsonPath("$.data.trackingNo").value("SF1234567890123"));
        assertEquals("WAIT_SELLER_RECEIVE", queryString("select status from t_after_sale where after_sale_id = ?", afterSaleId));
        assertEquals(1, queryInt("select count(*) from t_return_logistics where after_sale_id = ? and tracking_no = 'SF1234567890123'", afterSaleId));

        // 14. 卖家验货并确认退款：售后单/订单/支付单改为 REFUNDED，库存回增
        mockMvc.perform(post("/seller/after-sales/" + afterSaleId + "/confirm-refund")
                        .header("Authorization", sellerToken)
                        .contentType(JSON)
                        .content("{\"inspectResult\":\"PASS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.afterSaleStatus").value("REFUNDED"))
                .andExpect(jsonPath("$.data.orderStatus").value("REFUNDED"))
                .andExpect(jsonPath("$.data.refundAmount").value(59800))
                .andExpect(jsonPath("$.data.inventoryIncreased").value(2));

        // 15. 最终落库校验
        assertEquals("REFUNDED", queryString("select status from t_order where order_id = ?", orderId));
        assertEquals("REFUNDED", queryString("select status from t_after_sale where after_sale_id = ?", afterSaleId));
        assertEquals("REFUNDED", queryString("select status from t_payment where order_id = ?", orderId));
        assertEquals(skuStockBefore, queryInt("select available_stock from t_sku where sku_id = 2"));
        assertEquals(0, queryInt("select locked_stock from t_sku where sku_id = 2"));
        assertEquals(totalStockBefore + 2, queryInt("select total_stock from t_product where product_id = 1"));
        assertEquals(1, queryInt("select count(*) from t_notification where user_id = 1 and type = 'REFUND_SUCCESS'"));
        assertEquals(1, queryInt("select count(*) from t_notification where user_id = 2 and type = 'AFTER_SALE_APPLY' and content like ?", "%" + orderNo + "%"));
        assertEquals(1, queryInt("select count(*) from t_notification where user_id = 2 and type = 'AFTER_SALE_SHIPPED' and content like '%SF1234567890123%'"));
    }

    @Test
    @DisplayName("异常链路：禁用账号登录返回 40301，缺少 Idempotency-Key 下单返回 40000")
    void loginAndCreateOrder_invalidRequests_returnBizErrorCode() throws Exception {
        // 赵小满（13500000005）status=0，已被禁用
        mockMvc.perform(post("/auth/login")
                        .contentType(JSON)
                        .content("{\"phone\":\"13500000005\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(40301))
                .andExpect(jsonPath("$.message").value("账号已被禁用"));

        String buyerToken = login("13800000001", "xd-token-1", "BUYER");

        // 不传 Idempotency-Key
        mockMvc.perform(post("/orders")
                        .header("Authorization", buyerToken)
                        .contentType(JSON)
                        .content("{\"addressId\":1,\"cartItemIds\":[1]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(40000))
                .andExpect(jsonPath("$.message").value("缺少请求头 Idempotency-Key"));

        // 普通买家访问卖家接口，被拦截器拦截
        mockMvc.perform(get("/seller/after-sales").header("Authorization", buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(40301));
    }

    // ---------------------------------------------------------------- 辅助方法

    /** 登录并校验 token、角色，返回 Authorization 请求头的值 */
    private String login(String phone, String expectedToken, String expectedRole) throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/login")
                        .contentType(JSON)
                        .content("{\"phone\":\"" + phone + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.token").value(expectedToken))
                .andExpect(jsonPath("$.data.role").value(expectedRole))
                .andReturn();
        return "Bearer " + dataOf(result).path("token").asText();
    }

    private JsonNode dataOf(MvcResult result) throws Exception {
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        return objectMapper.readTree(body).path("data");
    }

    private int queryInt(String sql, Object... args) {
        Integer value = jdbcTemplate.queryForObject(sql, Integer.class, args);
        return value == null ? 0 : value;
    }

    private String queryString(String sql, Object... args) {
        return jdbcTemplate.queryForObject(sql, String.class, args);
    }
}