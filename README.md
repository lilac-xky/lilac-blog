<h1 align="center">🌸 Lilac Blog</h1>

<p align="center">
  一个基于 <b>Spring Boot 3</b> + <b>Vue 3</b> 的现代化双端博客系统
</p>

<p align="center">
  <img alt="Java" src="https://img.shields.io/badge/Java-17-007396?logo=openjdk&logoColor=white">
  <img alt="Spring Boot" src="https://img.shields.io/badge/Spring%20Boot-3.5.13-6DB33F?logo=springboot&logoColor=white">
  <img alt="MyBatis Plus" src="https://img.shields.io/badge/MyBatis--Plus-3.5.15-red">
  <img alt="Sa-Token" src="https://img.shields.io/badge/Sa--Token-1.45.0-ff69b4">
  <img alt="Redis" src="https://img.shields.io/badge/Redis-7.x-DC382D?logo=redis&logoColor=white">
  <img alt="Vue" src="https://img.shields.io/badge/Vue-3.5-42b883?logo=vuedotjs&logoColor=white">
  <img alt="Vite" src="https://img.shields.io/badge/Vite-8.0-646cff?logo=vite&logoColor=white">
  <img alt="Ant Design Vue" src="https://img.shields.io/badge/Ant%20Design%20Vue-4.2-1890ff">
  <img alt="License" src="https://img.shields.io/badge/License-MIT-blue.svg">
</p>

---

## 📖 简介

**Lilac Blog** 是一个前后端分离的博客平台，由三个独立模块组成：

- 🪴 **backend** — 基于 Spring Boot 3 的 REST API 服务
- 🛠️ **frontend-admin** — 面向博主的管理后台
- 🌐 **frontend-user** — 面向访客的博客前台

项目采用 **Sa-Token 双账号体系 + Redis 持久化会话**，admin 与 user 鉴权互相隔离；后端集成阿里云 OSS 存储与 SMTP 邮件服务；前端通过 OpenAPI 自动同步后端类型，全栈 TypeScript 友好。

## ✨ 特性

### 认证与账号

- 🔐 **双账号体系**：管理员 / 普通用户分别拥有独立 Token、互不影响
- 🧷 **Redis 会话持久化**：Sa-Token + sa-token-redis-jackson，重启后登录态不丢
- 🔑 **三种登录方式**：账号密码 / 邮箱验证码 / 设备免密一键登录
- 🖥️ **登录设备管理**：查看保持免密登录的设备，可逐个移除，本机受保护不可移除
- 📧 **邮箱验证码**：注册、找回密码、免密登录三类验证码，各自独立 key 与限流
- 🛂 **RBAC 权限体系**：角色 / 权限点管理，管理员支持 `*` 通配符

### 内容

- 📝 **文章模块**：草稿 / 待审核 / 已发布三态；分类、多标签、置顶、浏览量、封面图
- 🏷️ **分类与标签**：CRUD 全套接口，前后台分离的 VO/Entity 出参
- 🧠 **碎知（Note）**：学习时零散记录知识点，按主题（复用标签）整理成文章，全部私有
- ✨ **拾灵集（Spark）**：一闪而过的灵感，支持公开 / 私有可见性
- 📣 **系统公告**：草稿 / 已发布 / 已下线，前台弹窗展示并记录已读
- 💬 **消息中心**：审核结果与系统通知，未读数轮询
- 📊 **浏览量统计**：Redis 计数 + 定时同步落库

### 工程

- ☁️ **阿里云 OSS 上传**：头像 / 封面 / 正文图片三种场景，自动生成 WebP 缩略图
- 🧩 **前后端分离**：后端仅提供 JSON API，前端自由部署
- 📦 **OpenAPI 打通**：后端接口变更 → 前端 TS 客户端一键同步
- ✍️ **Markdown 编辑器**：md-editor-v3，前后台共用同一编辑/渲染体验
- 🎨 **开箱即用的 UI**：Ant Design Vue 4 + 自定义主题
- 🚀 **现代化工具链**：Vite 8 + Vue 3.5 + Pinia 3 + TypeScript 6
- 🛡️ **统一异常处理**：全局 `Result<T>` + 错误码枚举
- 🗑️ **逻辑删除**：MyBatis-Plus 自动附加 `isDeleted` 过滤条件

## 🏗️ 项目结构

```
lilac-blog/
├── backend/              # Spring Boot 后端
├── frontend-admin/       # Vue 3 管理后台
├── frontend-user/        # Vue 3 用户前台
├── docs/                 # 项目文档
│   ├── ARCHITECTURE.md   # 系统架构
│   ├── API.md            # API 文档
│   ├── DATABASE.md       # 数据库设计
│   ├── DEVELOPMENT.md    # 开发指南
│   └── NOTE.md           # 碎知模块设计
└── README.md
```

## 🛠️ 技术栈

### 后端

| 技术                | 版本     | 用途                     |
| ------------------- | -------- | ------------------------ |
| JDK                 | 17       | 运行环境                 |
| Spring Boot         | 3.5.13   | Web 框架                 |
| MyBatis-Plus        | 3.5.15   | ORM                      |
| Sa-Token            | 1.45.0   | 认证 / 授权              |
| sa-token-redis-jackson | 1.45.0 | Sa-Token 会话 Redis 持久化 |
| Spring Data Redis   | -        | Redis 客户端             |
| Spring Boot Mail    | -        | 邮件（验证码）           |
| Aliyun OSS SDK      | 3.18.4   | 对象存储                 |
| MySQL               | 8.x      | 数据库                   |
| Redis               | 7.x      | 缓存 / 会话 / 浏览量计数 |
| Hutool              | 5.8.44   | 工具库（含 UA 解析）     |
| FastJSON            | 1.2.83   | JSON 序列化              |
| Lombok              | -        | 样板代码生成             |

### 前端

| 技术            | 版本    | 用途           |
| --------------- | ------- | -------------- |
| Vue             | 3.5.31  | 框架           |
| Vite            | 8.0.3   | 构建工具       |
| TypeScript      | 6.0     | 类型系统       |
| Ant Design Vue  | 4.2.6   | UI 组件库      |
| md-editor-v3    | 6.5.0   | Markdown 编辑器 |
| Pinia           | 3.0.4   | 状态管理       |
| Vue Router      | 5.0.4   | 路由           |
| Axios           | 1.15    | HTTP 客户端    |
| @umijs/openapi  | 1.14    | API 类型生成（admin） |
| dayjs           | 1.11.13 | 时间处理（user） |
| json-bigint     | 1.0.0   | BigInt 解析（user） |

## 🚀 快速开始

### 前置条件

- JDK **17+**
- Maven **3.8+**
- Node.js **≥ 20.19** 或 **≥ 22.12**
- MySQL **8.x**
- Redis **7.x**（可选 6.x）

### 1. 克隆项目

```bash
git clone <your-repo-url>
cd lilac-blog
```

### 2. 初始化数据库

```sql
CREATE DATABASE `lilac-blog` DEFAULT CHARSET utf8mb4;
```

执行 [docs/DATABASE.md](./docs/DATABASE.md) 中的建表语句。碎知模块的建表与权限点脚本见 [docs/NOTE.md](./docs/NOTE.md)。

> ⚠️ **建表时务必执行 `user_device` 表**（见 DATABASE.md），否则登录时会因缺少设备凭证表而报错。
> 该表的 `isDeleted` 列必须为 `NOT NULL DEFAULT 0`，实体的 `isDeleted` 字段需显式初始化，否则插入会失败。

### 3. 启动 Redis

```bash
redis-server   # 默认端口 6379
```

> 建议开启 AOF 持久化（`appendonly yes`），否则 Redis 重启会导致全部登录态丢失。

### 4. 启动后端

```bash
cd backend
# 修改 src/main/resources/application-dev.yml 中的数据库 / Redis / 邮箱 / OSS 配置
mvn spring-boot:run
```

默认端口 `9090`，上下文路径 `/api`。

### 5. 启动管理后台

```bash
cd frontend-admin
npm install
npm run dev
```

### 6. 启动用户前台

```bash
cd frontend-user
npm install
npm run dev
```

## 🔐 登录机制说明

### 三种登录方式

| 方式 | 说明 | 适用场景 |
| --- | --- | --- |
| 账号密码 | 传统账号 + 密码 | 保底方式 |
| 邮箱验证码 | 验证码 5 分钟有效，60 秒重发限制 | 新设备、忘记密码 |
| 设备免密 | 登录时下发的长期凭证，一键进入 | 常用设备 |

### 会话有效期

| 场景 | 有效期 | 续期策略 |
| --- | --- | --- |
| 用户端 · 勾选「记住我」 | 30 天 | 滑动续期（剩余不足 1/4 时延长） |
| 用户端 · 未勾选 | 12 小时 | 同左，且仅存 `sessionStorage`，关浏览器即失效 |
| 管理端 | 12 小时 | 固定，不开放长期免登录 |

### 设备凭证

- 有效期 **90 天**，单账号最多保留 **4** 条（超出淘汰最早的一条）
- 库中只存 **SHA-256 摘要**，原文仅下发给客户端，即使数据库泄露也无法直接冒用
- 同一设备重复登录会**复用**已有记录，不会产生重复条目
- 设备名由 User-Agent 解析为 `Windows · Chrome` 这类可读标签
- **不支持移除本机**（会导致自己立即下线），前后端双重校验

> ⚠️ Windows 10 与 Windows 11 的 UA 均为 `Windows NT 10.0`，无法区分，统一显示为 Windows；
> 浏览器也无法获取操作系统登录用户名，因此设备名不含该信息。

## 📚 文档

完整文档请查看 [docs/](./docs/) 目录：

- [系统架构](./docs/ARCHITECTURE.md)
- [API 文档](./docs/API.md)
- [数据库设计](./docs/DATABASE.md)
- [开发指南](./docs/DEVELOPMENT.md)
- [碎知模块设计](./docs/NOTE.md)

各模块自身的 README：

- [backend/README.md](./backend/README.md)
- [frontend-admin/README.md](./frontend-admin/README.md)
- [frontend-user/README.md](./frontend-user/README.md)

## 🗺️ Roadmap

- [x] 用户 / 管理员认证体系（Sa-Token 双账号）
- [x] Redis 持久化登录态
- [x] 邮箱验证码注册、找回密码
- [x] 邮箱验证码免密登录
- [x] 设备免密登录与登录设备管理
- [x] 「记住我」与 token 无感续期
- [x] 管理后台、用户前台脚手架
- [x] 文章模块（CRUD、草稿 / 待审 / 发布）
- [x] 分类与标签管理
- [x] 碎知（知识碎片记录与整理）
- [x] 拾灵集（灵感收集，公开 / 私有）
- [x] 系统公告与已读记录
- [x] 消息中心与未读计数
- [x] RBAC 角色与权限管理
- [x] 阿里云 OSS 文件上传 + WebP 缩略图
- [x] 前台首页 / 文章列表 / 文章详情 / 归档
- [x] 浏览量统计
- [ ] 评论与点赞
- [ ] 全文搜索
- [ ] 密码加密升级为 BCrypt
- [ ] 第三方登录（GitHub / Gitee OAuth）

## 🤝 贡献

欢迎提交 Issue 与 PR！提交前请先阅读 [开发指南](./docs/DEVELOPMENT.md)。
