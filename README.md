# 饷店电商系统（xiangdian-mall）

《软件体系结构》课程项目，采用“分层 + 单体”架构的移动端电商系统。

- `xd-mall/`：后端，Spring Boot 2.7.18 + MyBatis-Plus 3.5.3.1 + MySQL 8，分层结构为 Controller → Service → Mapper → MySQL
- `xd-mall-web/`：前端，Vue 3 + Vite 5 + Vue Router + Pinia，共 16 个移动端页面

## 一、目录结构

```
xiangdian-mall
├── xd-mall/                 后端工程
│   ├── sql/xd_mall_init.sql 建库脚本（18 张表 + 测试数据）
│   ├── orders.http          接口测试文件（IDEA HTTP Client）
│   └── src
│       ├── main/            后端源码
│       └── test/            单元测试 + 集成测试（实验十）
├── xd-mall-web/             前端工程
├── 启动前后端.bat            一键启动脚本（可选）
└── 重置演示数据.bat          重新导入 xd_mall 初始数据
```

## 二、快速启动

1. 执行 `xd-mall/sql/xd_mall_init.sql` 初始化数据库 `xd_mall`（默认账号 root/root，可在 `application.yml` 中修改）。
2. 启动后端 `XdMallApplication`，接口根地址 `http://localhost:8080/api/v1`，接口文档 `http://localhost:8080/api/v1/doc.html`。
3. 启动前端：`cd xd-mall-web`，执行 `npm install` 后 `npm run dev`，浏览器打开 `http://127.0.0.1:5173`。

演示账号：买家 13800000001、卖家 13900000002（均为种子数据）。

## 三、测试说明（实验十）

在 `xd-mall` 目录下执行：

```bash
mvn test
```

测试分两层：

- **单元测试**（JUnit 5 + Mockito，不连数据库）：`OrderServiceImplTest`、`PaymentServiceImplTest`、`AfterSaleServiceImplTest`、`WechatSignUtilTest`，共 24 个用例，覆盖下单幂等、库存锁定、支付回调验签与幂等、售后退款状态机等核心逻辑。
- **集成测试**（`@SpringBootTest` + MockMvc + 真实 MySQL）：`MallOrderFlowIntegrationTest`，共 2 个用例，覆盖“加购 → 下单 → 支付回调 → 确认收货 → 申请售后 → 同意退货 → 寄回 → 确认退款”完整链路，请求依次经过 Controller、Service、Mapper 和数据库。

集成测试使用独立的测试库 `xd_mall_test`，与开发库 `xd_mall` 隔离，初始化命令：

```bash
mysql -uroot -proot < xd-mall/src/test/resources/sql/xd_mall_test_init.sql
```

## 四、协作说明

本项目按两人协作的方式管理代码：`main` 为主分支，功能开发在 `feature/*` 分支进行，完成后通过 Pull Request 合并。

每次提交测试代码前，先在 `xd-mall` 目录下执行 `mvn test`，确认 26 个用例全部通过后再推送，避免把失败的用例合进主分支。

集成测试依赖独立的测试库 `xd_mall_test`，运行前先执行 `mysql -uroot -proot < xd-mall/src/test/resources/sql/xd_mall_test_init.sql` 完成初始化。
