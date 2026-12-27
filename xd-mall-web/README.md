# xd-mall-web “饷店”前端（实验九 前端页面实现与前后端联调）

技术栈：Vue 3 + Vite 5 + Vue Router 4 + Pinia 2，移动端 430px 居中外壳，饷店红色主题，无第三方 UI 库。
后端：`xd-mall`（Spring Boot 2.7.18 + MyBatis-Plus，`http://localhost:8080/api/v1`）。

## 一、运行

```bash
# 1. 先启动后端 xd-mall（执行过 sql/xd_mall_init.sql）
# 2. 启动前端
cd xd-mall-web
npm install --registry=https://registry.npmmirror.com
npm run dev
# 浏览器打开 http://127.0.0.1:5173
```

`vite.config.js` 已配置代理：`/api` → `http://127.0.0.1:8080`，前端请求统一走 `/api/v1/...`，无跨域问题。

## 二、页面清单（16 页，除登录注册外 15 页）

| # | 路由 | 页面 | 调用的后端接口 |
| --- | --- | --- | --- |
| 1 | `/login` | 登录 / 注册 | `POST /auth/login`、`POST /auth/register` |
| 2 | `/` | 首页（搜索、分类、轮播、新品首发、推荐流） | `GET /categories`、`GET /products/new-arrivals`、`GET /products` |
| 3 | `/discover` | 一起逛（分类 + 排序 + 分页） | `GET /categories`、`GET /products?categoryId=&sort=&page=&size=` |
| 4 | `/search` | 搜索（热词、历史、结果） | `GET /products?keyword=` |
| 5 | `/product/:id` | 商品详情（主图、SKU 选择、加购/立即购买） | `GET /products/{id}`、`POST /cart/items` |
| 6 | `/cart` | 购物车（选中、改数量、删除、结算） | `GET /cart`、`PATCH /cart/items/{id}`、`DELETE /cart/items/{id}` |
| 7 | `/checkout` | 确认订单（地址、预览、备注、提交） | `GET /addresses`、`POST /orders/preview`、`POST /orders`（带 `Idempotency-Key`） |
| 8 | `/pay/:orderId` | 收银台（倒计时、预支付、模拟支付回调、超时取消） | `POST /payments/wechat/prepay`、`POST /payments/wechat/notify`、`POST /internal/orders/{id}/timeout-cancel` |
| 9 | `/orders` | 订单列表（状态筛选） | `GET /orders?buyerId=&status=` |
| 10 | `/order/:orderId` | 订单详情（确认收货、去支付、填写退货物流） | `GET /orders/{id}`、`POST /orders/{id}/confirm`、`POST /after-sales/{id}/return-shipment` |
| 11 | `/address` | 收货地址管理 | `GET /addresses`、`POST /addresses` |
| 12 | `/notifications` | 消息通知（未读筛选、已读） | `GET /notifications`、`PATCH /notifications/{id}/read` |
| 13 | `/after-sale/apply` | 申请售后（退货退款/仅退款、凭证上传） | `POST /files/images`、`POST /after-sales` |
| 14 | `/mine` | 我的（个人中心、订单入口） | `GET /notifications`（未读数） |
| 15 | `/seller` | 卖家中心（商品管理/审核模拟、售后处理） | `GET /seller/products`、`POST /internal/products/{id}/audit`、`GET /seller/after-sales`、`GET /seller/after-sales/{id}`、`POST /seller/after-sales/{id}/agree-return`、`POST /seller/after-sales/{id}/confirm-refund` |
| 16 | `/seller/publish` | 发布商品（图片上传、SKU 规格） | `POST /files/images`、`POST /seller/products` |

## 三、演示账号（数据来自 xd_mall_init.sql）

| 账号 | 手机号 | 角色 | token |
| --- | --- | --- | --- |
| 张女士 | 13800000001 | 买家 | `xd-token-1` |
| 李老板 | 13900000002 | 卖家 | `xd-token-2` |
| 王先生 | 13700000003 | 买家 | `xd-token-3` |

## 四、联调要点

- 统一响应 `{code, message, data}`，`code=0` 成功；`src/api/request.js` 统一解包，非 0 抛出 `ApiError(code, message, data)`。
- 登录态：`localStorage` 保存 token 和用户信息，请求头 `Authorization: Bearer xd-token-{userId}`；路由守卫对 `/cart`、`/checkout` 等需要登录的页面跳转 `/login?redirect=`；`/seller/**` 额外校验卖家角色。
- 下单幂等：每次结算生成一个 `Idempotency-Key`，重复提交返回同一笔订单。
- 支付回调验签：收银台“模拟支付成功”按真实回调格式组装 JSON，`X-Wx-Sign = MD5(原文 + "&key=xd_mall_wechat_notify_key_2026")` 由前端 `blueimp-md5` 计算后发给 `POST /payments/wechat/notify`（仅演示，真实项目密钥只在服务端）。
- 图片：商品图放在 `public/img/`，文件名与 SQL 中 `main_image` 一致（`/img/p1-main.jpg` 等）；上传图片返回 `/api/v1/uploads/xxx`，经代理访问。
