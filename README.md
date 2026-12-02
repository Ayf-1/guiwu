# 归物 · 校园失物招领平台

发布丢失 / 拾取信息后，系统自动用**图像指纹 + 文本相似度**找出可能匹配的另一条信息，并驱动“匹配 → 认领 → 完成”的闭环。

[![CI](https://github.com/Ayf-1/guiwu/actions/workflows/ci.yml/badge.svg)](https://github.com/Ayf-1/guiwu/actions/workflows/ci.yml)

> 当前进度：P0–P6 已完成（骨架、物品发布、匹配、认领、管理端与数据看板、Docker 部署）。
> 完整排期见文末。

## 界面预览

| 首页 | 物品详情与匹配 |
|---|---|
| ![首页](docs/screenshots/home.png) | ![物品详情](docs/screenshots/item-detail.png) |

| 数据看板 | 物品管理 |
|---|---|
| ![数据看板](docs/screenshots/admin-dashboard.png) | ![物品管理](docs/screenshots/admin-items.png) |

## 演示视频

[B 站：归物｜校园失物招领平台 Java + Vue3 全栈项目演示](https://www.bilibili.com/video/BV11y1CzcEXc/)

## 功能规划

### 用户端
- 注册 / 登录 / JWT 鉴权
- 发布丢失或拾取信息（图片、分类、地点、时间）
- 浏览、搜索、筛选物品列表
- 自动匹配候选：图片指纹 + 中文文本相似度
- 认领申请、发布人确认、完成归档
- 站内通知
- 我的发布 / 我的认领

### 管理端
- 数据看板：发布趋势、匹配率、认领完成率
- 物品管理：审核、下架、恢复
- 认领管理：查看认领单与处理状态

## 技术栈

| 层 | 技术 |
|---|---|
| 后端 | Java 17、Spring Boot 3.5、Spring Web、Spring Security、JWT |
| 持久层 | MyBatis-Plus、MySQL 8 |
| 缓存 | Redis、Spring Data Redis（Lettuce），不可用时自动降级 |
| 匹配 | 纯 JDK 实现：pHash 图像指纹 + 中文 bigram Jaccard |
| 前端 | Vue 3、Vite 7、Vue Router 4、Pinia、Element Plus、ECharts、Axios、SCSS |
| 测试 | JUnit 5 |
| 部署 | Docker、Docker Compose、Nginx |
| 工具 | Hutool、Lombok、Maven、Git |

Redis 只用在两个地方：未读数缓存（60 秒）和发布防重复提交（30 秒 SETNX）。它**不是启动必需**，不可用时自动降级为数据库查询和放行，故障期间有 30 秒冷却避免反复等待超时。项目已提供 Docker Compose，把 MySQL + Redis + 后端 + Nginx 前端串起来。

不引入向量库和消息队列 —— 候选池裁剪后只有几百条，64 位指纹比对是微秒级，加了反而增加没有收益的复杂度。

## 目录结构

```
guiwu/
├── backend/                  # Spring Boot 后端
│   ├── sql/schema.sql        # 建库建表脚本
│   ├── src/main/java/org/example/guiwu/
│   ├── Dockerfile
│   ├── application-local.yml.example
│   └── pom.xml
├── frontend/                 # Vue 3 前端
│   ├── src/
│   ├── Dockerfile
│   ├── nginx.conf
│   └── package.json
├── docker-compose.yml
├── .env.example
└── README.md
```

## 快速开始

### 1. 建库

```bash
mysql --default-character-set=utf8mb4 -uroot -p < backend/sql/schema.sql
```

默认数据库名：`guiwu`。

### 2. 配置数据库密码

```bash
cd backend
cp application-local.yml.example application-local.yml
```

编辑 `application-local.yml`，填入本机 MySQL 用户名和密码。该文件已加入 `.gitignore`。

### 3. 启动后端

```bash
cd backend
mvn spring-boot:run
```

后端端口：`1237`。首次启动会自动创建管理员账号。

> Redis 是可选的：本机没有 Redis 也能启动和完整使用，只是未读数改为直接查数据库、防重复提交不生效。

### 4. 启动前端

```bash
cd frontend
npm install
npm run dev
```

浏览器打开 Vite 输出的地址（通常是 `http://localhost:5173`）。

### 5. 演示账号

| 角色 | 账号 | 密码 |
|---|---|---|
| 管理员 | `admin` | `admin123` |
| 演示用户 | `lost_owner` | `123456` |
| 普通用户 | 自行注册 | - |

演示用户下有一条“图书馆丢失蓝色校园卡”，与管理员发布的“图书馆捡到蓝色校园卡”已经产生匹配记录，登录后可在物品详情页看到匹配分。

### 6. 认领演示流程

1. 用 `lost_owner / 123456` 登录 → 我的发布 → 打开“图书馆丢失蓝色校园卡” → 点击匹配候选进入“图书馆捡到蓝色校园卡” → 申请认领；
2. 用 `admin / admin123` 登录 → 后台右上角“前往前台” → 我的认领 → 我收到的 → 同意；
3. 回到 `lost_owner`，物品详情会显示联系方式；`admin` 再点“标记完成”，双方物品都会变为已完成。

## Docker 一键启动（可选）

```bash
cp .env.example .env
# 修改 .env 中的 MYSQL_ROOT_PASSWORD 和 JWT_SECRET
docker compose up -d --build
```

- 前端：`http://localhost:8080`
- 后端：`http://localhost:1237`
- MySQL 宿主机端口 `3307`，Redis 宿主机端口 `6380`，避免和本机已有服务冲突
- 前端 Nginx 已配置 `/api` 与 `/uploads` 反向代理
- 首次构建会下载依赖，耗时较长；数据库初始化只在 `mysql-data` 卷为空时执行
- 需要完全重建时执行 `docker compose down -v`

## 主要接口

| 模块 | 接口 |
|---|---|
| 用户 | `POST /api/user/login`、`POST /api/user/add`、`GET /api/user/current` |
| 物品 | `GET /api/item/page`、`GET /api/item/detail/{id}`、`POST /api/item`、`GET /api/item/my`、`PUT /api/item/{id}`、`DELETE /api/item/{id}` |
| 匹配 | `GET /api/item/{id}/matches` |
| 认领 | `POST /api/claim`、`GET /api/claim/my`、`GET /api/claim/received`、`POST /api/claim/{id}/approve`、`reject`、`complete` |
| 通知 | `GET /api/notification/page`、`GET /api/notification/unread-count`、`POST /api/notification/read/{id}`、`read-all` |
| 管理端 | `GET /api/admin/item/page`、`POST /api/admin/item/{id}/offline`、`restore`、`GET /api/admin/claim/page`、`GET /api/admin/analytics/overview` |
| 健康检查 | `GET /api/health` |

## 核心设计

```mermaid
flowchart LR
    Browser[Vue 3 + Element Plus] -->|JWT / REST| API[Spring Boot 3]
    API --> MySQL[(MySQL 8)]
    API --> Redis[(Redis)]
    API --> Match[pHash + 中文 bigram Jaccard]
    API --> Upload[本地图片存储 / Nginx 代理]
```

### 匹配算法

1. 图片缩放到 32×32 灰度图，做 DCT，取左上 8×8 低频，按中位数二值化得到 64 位指纹；
2. 两条指纹的汉明距离换算成图像相似度；
3. 标题 + 描述按字符 bigram 切分，计算 Jaccard 相似度；
4. 加权融合分类、区域、时间因素，分数 ≥ 0.55 的写入匹配记录，详情页按分数展示前 20 条。

候选池只取“相反类型 + 未完成 + 近 180 天 + 不同发布人”，最多 500 条，所以同步计算即可，不需要消息队列。全部是纯 JDK 代码，不依赖外部 AI 服务，无网络也能运行。

### 匹配落库与通知

发布或编辑信息后，系统先删除该信息旧的 `PENDING` 匹配，再重算候选并写入 `item_match`。匹配双方都会收到站内通知；编辑信息不会重复发通知。下架时会清理未处理的匹配，并按真实记录重算双方的 `match_count`，避免计数漂移。

### Redis 降级策略

未读数缓存未命中时查数据库并回填 60 秒；发布防重复提交用 `SETNX` 锁定 30 秒。Redis 抛异常时进入 30 秒冷却期，期间所有 Redis 操作直接走降级分支，不会让每次请求都等待连接超时。

### 数据看板

统计用户数、物品总数、当前在架、匹配记录、认领单、认领完成率和匹配覆盖率；展示近 7 天发布/认领趋势、分类分布和区域分布。数据量是校园级，直接在 Java 中分组聚合，不引入额外的分析型数据库。

### 认领状态机与并发控制

状态流转：`PENDING → APPROVED / REJECTED`，`APPROVED → COMPLETED`。同意后物品进入 `CLAIMING`；完成时把匹配双方物品都置为 `COMPLETED`。

`claim` 表用 `(item_id, active_key)` 唯一索引保证同一物品同时只有一笔进行中的认领：进行中时 `active_key = item_id`，结束置 `NULL`。MySQL 唯一索引允许多个 NULL，因此不需要额外的分布式锁。

状态变更使用带原状态条件的 UPDATE（例如 `WHERE status = 'PENDING'`），重复点击或并发请求只会成功一次。Redis 的 5 秒 SETNX 只用于防连点，不作为正确性保证。联系方式在认领通过后才对该申请人开放；有进行中认领的物品不允许下架。

## 面试讲解点

1. **为什么自己实现 pHash**：不依赖外部服务，成本为 0，算法可解释；候选池裁剪到 500 条以内，64 位指纹比较是微秒级。
2. **匹配为什么同步**：先裁剪候选池，单次计算量很小，同步返回更简单且没有事务提交竞态；等数据量上来再考虑异步或向量检索。
3. **认领并发**：唯一索引 + 带原状态条件的 UPDATE，保证状态只流转一次；Redis 的 SETNX 只做防连点，不承担正确性。
4. **Redis 故障降级**：失败后进入 30 秒冷却，读走数据库、写放行，不让缓存故障拖垮主流程。
5. **主动不引入的技术**：向量库、消息队列、微服务。当前规模不需要，说明取舍比堆技术更能体现工程判断。

## GitHub 上传前检查清单

1. 不提交 `application-local.yml`、`.env`、`uploads/`、`target/`、`node_modules/`、`dist/`。
2. 搜索 `sk-`、`password`、`api-key`，确认仓库里没有真实密钥。
3. 不提交数据库导出、真实用户数据和聊天记录。
4. 截图和演示视频放到 `docs/` 或图床，README 用链接引用。
5. 建议分模块提交，不要一次性 `git add .`。
6. 仓库已提供 MIT `LICENSE`。

## 排期

| 阶段 | 内容 | 状态 |
|---|---|---|
| P0 | 工程骨架、登录注册、建表脚本 | 已完成 |
| P1 | 物品发布 / 列表 / 详情 / 上传 | 已完成 |
| P2 | pHash 与文本相似度工具类 + 单元测试 | 已完成 |
| P3 | 匹配落库、结果展示、站内通知、Redis | 已完成 |
| P4 | 认领状态机、我的发布 / 认领 | 已完成 |
| P5 | 管理端、数据看板 | 已完成 |
| P6 | Docker Compose、部署、演示材料 | 已完成 |
