# 毛球管家 · Pet Service System (Full-Stack Upgraded Edition)

一套基于 **Vue 3 + Vite + Pinia + Element Plus + ECharts** 与 **Spring Boot 3 + Spring Security (JWT) + Flyway + MySQL 8.4** 构建的全栈宠物洗护造型预约与直营门店数字化运营系统，通过 **Nginx 统一反向代理网关** 与 **Docker Compose** 一键编排运行。

## 核心特性

### 1. 品牌门户与沉浸式预订体验
- **自然奢护视觉系统**：高对比度森林绿与暖象牙白设计语言、中文化组件与全端响应式适配（桌面端 / 平板 / 手机抽屉菜单）。
- **护理服务目录**：支持按分类（日常护理 / 美容造型 / 猫咪护理 / SPA奢护 / 专项护理）筛选、关键词检索与价格/时长排序，展示热门优选标识。
- **直营门店网络**：实时计算并展示各门店今日工位余位、营业时段、并行洗护工位容量、值班店长及一键拨号预约。
- **真实宠主五星口碑墙**：自动聚合已完成订单的宠主实名脱敏五星评价。

### 2. 宠物家长个人空间 (`/app/*`)
- **双通道认证**：支持 **电子邮箱** 或 **11 位手机号** 登录，修改邮箱自动无缝刷新 JWT 会话凭证。
- **精细化爱宠档案**：支持狗狗、猫咪、兔兔、小宠等多物种，记录周岁+月龄、体重、性别、绝育状态及洗护敏感注意事项。
- **可视化时段工位预约**：实时调用 `/api/appointments/availability` 渲染每 30 分钟工位余位网格，支持**自助在线改期/换店**、**结构化原因取消**、**查看美容师护理小结**及**发表五星评价**。

### 3. 个性化流式 AI 宠物管家 (`/assistant`)
- **实时业务与个人档案感知**：自动关联门店价目表、营业时段、当前登录宠主的爱宠档案与近期预约小结，提供针对性洗护与健康建议。
- **无损 SSE 流式对话与 Markdown 渲染**：支持多会话管理、在线重命名、删除、一键停止生成、回答复制与安全 Markdown 排版。

### 4. 店长数字化运营后台 (`/admin/*`)
- **多周期 ECharts 经营看板**：支持 **近 7 / 14 / 30 天** 营收与到店单量动态切换、服务点单占比、各门店接单统计及 UTF-8 CSV 经营报表导出。
- **预约排班与护理小结抽屉**：支持按门店/状态/客户姓名/手机号秒级检索，确认、完单、未到店 (`NO_SHOW`)、取消全生命周期流转，并可撰写**美容师护理小结**同步给宠主。
- **护理服务与直营门店全量 CRUD**：支持服务定价/工时/主题色/热门/上下架管理，以及门店新增、营业时间、并行美容工位容量与停复业配置。
- **客户与爱宠 360° CRM**：准确统计实收消费与完单次数，点击客户即可在抽屉中查阅其名下所有爱宠健康档案与历史订单。

## 演示体验账号

| 角色 | 登录邮箱 | 登录手机号 | 密码 | 说明 |
| :--- | :--- | :--- | :--- | :--- |
| **店长管理端 (`ADMIN`)** | `admin@petservice.local` | `13800000001` | `Admin123!` | 经营看板、排班、服务/门店/客户管理 |
| **宠物家长端 (`USER`)** | `user@petservice.local` | `13800000002` | `User123!` | 含「豆豆」「年糕」档案、历史护理小结与待办预约 |

## 快速启动 (Docker Compose)

1. 准备环境变量文件：
   ```powershell
   Copy-Item .env.example .env
   ```
2. 构建并启动全部容器（含 Flyway 自动迁移与幂等演示数据初始化）：
   ```powershell
   docker compose up -d --build
   ```
3. 健康检查与访问：
   - 统一网关健康检查：<http://localhost:8080/health>
   - 后端 API 健康检查：<http://localhost:8080/api/health>
   - 浏览器访问入口：<http://localhost:8080/>

## 云服务器生产部署（Ubuntu 22.04）

生产环境使用独立的 `docker-compose.prod.yml`（默认监听 `80` 端口、**不暴露 MySQL 公网端口**、启用日志轮转、MySQL 与 JVM 内存限制、阿里云 Maven 与 npmmirror 国内构建加速）：

```bash
git clone https://github.com/fanzihan1/PetServiceSystem.git
cd PetServiceSystem
chmod +x deploy/server-setup.sh
SERVER_IP=你的公网IP bash deploy/server-setup.sh
```

如需启用 AI 宠物管家，编辑服务器上生成的 `.env` 填入 `DEEPSEEK_API_KEY`，然后执行：

```bash
sudo docker compose -f docker-compose.prod.yml up -d backend
```

## 容器架构与端口规划

```text
Browser
   |
   v
Nginx Gateway (:8080 -> :80) [Gzip + SSE Unbuffered Proxy]
   |-- /health   -> 网关健康检查
   |-- /api/*    -> backend:8080 (Spring Boot 3 + Flyway V1~V6)
   `-- /*        -> frontend:80  (Vue 3 + Element Plus + ECharts)

backend:8080  -> mysql:3306 (Host Port: ${MYSQL_PORT:-3307})
```
