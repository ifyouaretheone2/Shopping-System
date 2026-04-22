# 小体量商城系统（JS + Java，无数据库）

这是一个前后端分离的最小商城示例：

- 后端：Java Spring Boot（内存存储，不连接数据库）
- 前端：原生 HTML + CSS + JavaScript
- 功能：商品列表、加入购物车、删除/清空购物车、下单、查看订单

## 目录结构

```text
backend/   Java 后端
frontend/  JS 前端
```

## 启动方式

### 1) 启动后端

```bash
cd backend
mvn spring-boot:run
```

默认接口地址：`http://localhost:8080/api`

### 2) 启动前端

前端是静态页面，直接用任意静态服务器打开 `frontend` 目录即可。

例如（如果你有 Node.js）：

```bash
npx serve frontend
```

浏览器访问输出的本地地址（通常是 `http://localhost:3000`）。

## 接口简表

- `GET /api/products` 商品列表
- `GET /api/cart` 购物车
- `POST /api/cart` 加购（`productId`, `quantity`）
- `DELETE /api/cart/{productId}` 删除购物车项
- `DELETE /api/cart` 清空购物车
- `POST /api/checkout` 下单（`customerName`, `address`）
- `GET /api/orders` 订单列表

## 说明

- 本项目**不使用数据库**，数据全部在后端内存中维护。
- 重启后端后，购物车和订单会重置。
