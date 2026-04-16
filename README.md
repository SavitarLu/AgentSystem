# AgentSystem

一个前后端分离的管理后台骨架项目，当前已经具备登录鉴权、用户管理、用户组管理、权限管理、系统设置、仪表盘与审计报表能力。

## 项目结构

- `backend`：Spring Boot 3 + JPA + JWT，提供认证、管理接口和审计日志。
- `frontend`：Vue 3 + Vite + Element Plus，提供后台管理界面。

## 当前功能

- 登录与 JWT 鉴权
- 欢迎页与统计概览
- 用户 CRUD
- 用户组与权限点维护
- 系统设置维护
- 操作审计与报表筛选

## 本轮已做的优化

- 补上了真正的权限校验：后端接口按权限拦截，前端菜单和路由按权限展示。
- 修复用户组绑定用户/权限时静默忽略无效 ID 的问题，现在会明确返回错误。
- 补充用户组名称唯一校验，并统一了多处服务层的输入 trim 逻辑。
- 去掉危险的默认外部数据库地址、密码和固定 JWT 密钥，改为更安全的本地默认值和环境变量覆盖方式。

## 本地启动

### 后端

1. 准备 MySQL 8+ 数据库。
2. 按需设置环境变量：

```bash
export DB_HOST=localhost
export DB_PORT=3306
export DB_NAME=agent_system
export DB_USERNAME=root
export DB_PASSWORD=your-password
export APP_JWT_SECRET=change-this-to-a-long-random-string
```

3. 启动：

```bash
cd backend
./mvnw spring-boot:run
```

如果本地没有 `mvnw`，也可以直接使用系统安装的 `mvn spring-boot:run`。

### 前端

```bash
cd frontend
npm install
npm run dev
```

默认访问地址：

- 前端：`http://localhost:5173`
- 后端：`http://localhost:8080`

## 默认演示账号

- 用户名：`admin`
- 密码：`123456`

首次启动时会自动初始化演示数据和基础权限。

## 直接连接已配置服务器数据库

远程数据库已经配置在 `115.190.25.67:3306`，项目本地可直接使用：

一键同时启动前后端：

```bash
cd /Users/luxinyu/work/个人/git/AgentSystem
./start-agentsystem.sh
```

如果你只想单独启动后端：

```bash
cd /Users/luxinyu/work/个人/git/AgentSystem/backend
./run-with-server-db.sh
```

这个脚本会自动读取本地忽略提交的 [`.env.remote-db.local`](/Users/luxinyu/work/个人/git/AgentSystem/backend/.env.remote-db.local)。

前端照常启动：

```bash
cd /Users/luxinyu/work/个人/git/AgentSystem/frontend
npm run dev
```
