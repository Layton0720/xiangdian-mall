# xd-mall “饷店”电商系统后端

软件体系结构 实验八 对应的完整后端工程，技术栈与报告一致：
Spring Boot 2.7.18 + MyBatis-Plus 3.5.3.1 + MySQL 8 + JDK 8 + Maven，包名 `com.xiangdian.mall`，`context-path=/api/v1`。

## 一、运行步骤

1. 执行 `sql/xd_mall_init.sql` 初始化数据库（建库 `xd_mall`、18 张表、测试数据）。
2. 修改 `src/main/resources/application.yml` 里的数据库账号密码（默认 root / root）。
3. 启动 `XdMallApplication`，控制台出现“启动成功”，接口根地址 `http://localhost:8080/api/v1`。
4. 用 IntelliJ IDEA 打开 `orders.http` 逐条点击运行（或在终端 `curl`）。

## 二、目录结构

```
xd-mall
├── pom.xml
├── orders.http                      接口测试（IDEA HTTP Client）
├── sql/xd_mall_init.sql             建库脚本（与实验八报告一致）
└── src/main
    ├── resources/application.yml
    └── java/com/xiangdian/mall
        ├── XdMallApplication.java
        ├── common/    Result、PageResult、BizException、GlobalExceptionHandler、AuthContext、JsonUtil
        ├── config/    MybatisPlusConfig（分页）、AuthInterceptor、WebConfig
        ├── util/      WechatSignUtil（回调验签，实验六 S7）
        ├── entity/    18 个实体（与 18 张表一一对应）
        ├── mapper/    18 个 Mapper（单表继承 BaseMapper；Sku/Order/CartItem/Product 另带条件更新 SQL）
        ├── dto/       请求体（19 个）
        ├── vo/        响应体（29 个）
        ├── service/   9 个业务接口 + impl 实现
        └── controller/ 14 个控制器
```

## 三、鉴权说明（与实验五 API 约定一致）

- 登录：`POST /auth/login {"phone":"13800000001"}`，返回 `token`（演示实现：`xd-token-{userId}`）。
- 之后请求带 `Authorization: Bearer xd-token-1`。
- `/seller/**` 需要卖家角色（如李老板 `xd-token-2`），否则返回 `code=40301 需要卖家账号登录`。
- 免登录：商品浏览 `/products/**`、微信回调 `/payments/wechat/notify`、内部接口 `/internal/**`。
- 需要登录：`/cart/**`、`/addresses/**`、`/notifications/**`、`/after-sales`（买家操作）、`/seller/**`。
- 下单相关接口与报告里的 `orders.http` 一致，仍可直接传 `buyerId`，不传则取登录用户。

## 四、与实验五 API 的对应

| 模块 | 接口 |
| --- | --- |
| 登录/地址 | `POST /auth/login`，`GET/POST /addresses` |
| 商品 | `GET /products`、`GET /products/{id}`、`GET /products/new-arrivals`、`POST /files/images`、`POST/GET /seller/products`、`POST /internal/products/{id}/audit` |
| 购物车 | `POST /cart/items`、`GET /cart`、`PATCH /cart/items/{id}`、`DELETE /cart/items/{id}` |
| 订单 | `POST /orders/preview`、`POST /orders`、`GET /orders`、`GET /orders/{id}`、`POST /internal/orders/{id}/timeout-cancel` |
| 支付 | `POST /payments/wechat/prepay`、`POST /payments/wechat/notify` |
| 库存（内部） | `POST /internal/inventory/lock`、`/release`、`/deduct` |
| 售后 | `POST /after-sales`、`POST /after-sales/{id}/return-shipment`、`GET /seller/after-sales/{id}`、`POST /seller/after-sales/{id}/agree-return`、`POST /seller/after-sales/{id}/confirm-refund` |
| 通知 | `GET /notifications`、`PATCH /notifications/{id}/read` |

分页响应统一为 `{"code":0,"message":"ok","data":{"records":[...],"total":n,"page":1,"size":10}}`（与报告订单列表响应一致）。

## 五、业务约定与状态码

- 金额单位：分（INT）；状态字段直接存接口状态码（订单 `WAIT_PAY/PAID/CANCELLED/COMPLETED/REFUNDED` 等）。
- 错误码：`40001` 库存不足/已售罄、`40000` 参数错误、`40100` 回调验签失败、`40101` 未登录、`42201` 售后超期、`42202` 不满足超时取消、`40301` 角色不符、`404xx` 资源不存在、`50000` 系统异常。
- 幂等：`POST /orders` 必须带 `Idempotency-Key`，对应 `t_order.idempotency_key` 唯一索引，重复提交返回同一笔订单。
- 库存：锁定/扣减/释放全部是条件更新（`WHERE available_stock >= qty` 或 `locked_stock >= qty`），影响行数为 0 即失败，防超卖。
- 支付回调：先验签（`X-Wx-Sign = MD5(原文 + "&key=" + xd.wechat.notify-key)` 大写），再按交易号幂等、按订单号推进，`markPaid` 条件更新影响行数为 0 时不重复扣库存。
- 售后期限：`订单创建时间 + 15 天`（表结构未单设签收时间字段），超期生成驳回售后单并返回 `42201`。
- 微信预支付、审核回调为演示实现，未接真实微信/审核系统。
