# CODEBUDDY.md This file provides guidance to CodeBuddy when working with code in this repository.

## 常用命令

- `cd frontend && npm install`
  - 安装前端依赖。修改 `frontend/package.json`、初次拉起项目或切换机器后先执行。

- `cd frontend && npm run dev`
  - 启动前端开发服务器，默认端口 `5173`。开发阶段 `/api` 会通过 Vite 代理转发到 `http://localhost:8080`。

- `cd frontend && npm run build`
  - 执行前端生产构建。当前仓库没有单独的前端 lint 脚本，这条命令也是主要的前端构建校验入口。

- `export JAVA_HOME=/opt/homebrew/opt/openjdk/libexec/openjdk.jdk/Contents/Home && export PATH="$JAVA_HOME/bin:/opt/homebrew/bin:$PATH" && cd backend && mvn spring-boot:run`
  - 启动后端。项目按 Java 21 编译，默认连接 `application.yml` 中配置的 MySQL；如需切库，优先覆盖 `DB_HOST`、`DB_PORT`、`DB_NAME`、`DB_USERNAME`、`DB_PASSWORD`。

- `export JAVA_HOME=/opt/homebrew/opt/openjdk/libexec/openjdk.jdk/Contents/Home && export PATH="$JAVA_HOME/bin:/opt/homebrew/bin:$PATH" && cd backend && mvn test`
  - 运行全部后端测试。测试环境会自动切到 `application-test.yml`，使用 H2 内存库，不会直接写入远程 MySQL。

- `export JAVA_HOME=/opt/homebrew/opt/openjdk/libexec/openjdk.jdk/Contents/Home && export PATH="$JAVA_HOME/bin:/opt/homebrew/bin:$PATH" && cd backend && mvn -Dtest=AuthControllerTest test`
  - 仅验证登录与 JWT 获取当前用户链路，适合快速确认鉴权改动没有破坏核心流程。

- `export JAVA_HOME=/opt/homebrew/opt/openjdk/libexec/openjdk.jdk/Contents/Home && export PATH="$JAVA_HOME/bin:/opt/homebrew/bin:$PATH" && cd backend && mvn -Dtest=AdminModulesTest test`
  - 仅验证欢迎页、权限、用户组、系统设置、报表查询等管理模块接口。

## 架构概览

仓库是一个前后端分离的后台管理系统，根目录下只有 `frontend` 和 `backend` 两个项目，没有额外的 monorepo 编排层。前端的关键入口是 `frontend/package.json`、`frontend/src/router/index.js`、`frontend/src/services/auth.js`；后端的关键入口是 `backend/pom.xml`、`backend/src/main/resources/application.yml` 和 `backend/src/main/java/com/codebuddy/demo` 下的控制器、服务、实体与仓储层。

前端基于 Vue 3 + Vite + Element Plus。应用入口在 `frontend/src/main.js`，`frontend/src/App.vue` 仅负责渲染路由。实际的后台壳子在 `frontend/src/layouts/MainLayout.vue`：左侧是固定导航栏，包含“欢迎页、用户管理、报表查询、系统设置、用户组管理、权限管理”，右侧是内容区和顶部标题。路由集中定义在 `frontend/src/router/index.js`；`/login` 是游客页，`/welcome`、`/users`、`/reports`、`/settings`、`/groups`、`/permissions` 是登录后页面。路由守卫依赖 `frontend/src/utils/auth.js` 中的本地 token，未登录会被重定向到登录页。

前端的数据访问全部走 `frontend/src/services/auth.js` 和 `frontend/src/services/http.js`。`http.js` 是统一的 Axios 实例：请求时自动附带 JWT，响应若返回 `401`，会清空本地会话并跳回登录页。`auth.js` 以此封装了认证、欢迎页摘要、用户 CRUD、用户组 CRUD、权限 CRUD、报表查询和系统设置更新接口。页面层不直接拼接请求地址，而是通过这些封装函数完成交互。

页面按职责拆分在 `frontend/src/views`。`LoginView.vue` 现在展示“智能执行系统”登录页，并把登录返回的 `token`、用户信息、登录 IP、登录时间一起写入本地会话。`WelcomeView.vue` 是独立欢迎页：页面启动后会请求 `/api/dashboard/summary`，展示实时日期时间、本次登录 IP、滚动公告、统计卡片和最新操作日志。`UserManagementView.vue` 负责 `app_user` 的增删改查。`UserGroupManagementView.vue` 负责维护用户组、选择组成员和绑定权限。`PermissionManagementView.vue` 维护权限点定义。`ReportsView.vue` 负责按模块、关键字、时间范围查询审计日志。`SystemSettingsView.vue` 用于查看和更新系统配置项。

后端是 Spring Boot 3 应用，启动类是 `backend/src/main/java/com/codebuddy/demo/DemoApplication.java`。整体采用典型的 `controller -> service -> repository -> model` 分层：控制器暴露 HTTP API，服务层承载业务逻辑和审计记录，仓储层基于 Spring Data JPA 访问数据库，实体层映射 MySQL 表结构，DTO 层负责接口出入参。

认证主流程由 `AuthController`、`AuthService`、`JwtService` 和 `JwtAuthInterceptor` 共同完成。登录接口 `POST /api/auth/login` 会先按用户名查询 `app_user`，再优先用 BCrypt 校验密码；如果数据库中仍残留旧的明文密码，`AuthService` 会在首次登录成功时自动升级为 BCrypt 哈希。登录成功后，控制器会记录登录审计日志，并把 JWT、当前用户、登录 IP、登录时间一起返回前端。`JwtAuthInterceptor` 被挂到所有受保护接口上，负责校验 Bearer Token、解析用户名并回查数据库用户，然后把当前用户对象塞进请求属性供控制器继续使用。

数据库默认连接远程 MySQL `login_system`。现有登录表 `app_user` 只包含 `id`、`username`、`password` 三列，实体 `UserAccount` 直接映射这张表。为了支撑后台功能，应用还会通过 JPA 自动维护几张附加表：`sys_user_group`、`sys_user_group_member`、`sys_permission`、`sys_user_group_permission`、`sys_system_setting`、`sys_operation_log`。其中，用户组和权限用于构建组织权限能力，系统设置驱动欢迎页公告与可编辑配置，操作日志支撑欢迎页最近动态和报表查询。

`DataInitializer` 会在启动时补齐最小可用数据：若 `admin` 不存在则创建默认账号；若关键权限、超级管理员组和基础系统配置不存在则自动初始化。这样即使数据库是新库，也能直接登录并看到菜单与欢迎页内容。`UserGroupManagementService` 负责把用户和权限绑定到用户组；`PermissionManagementService` 维护权限点；`SystemSettingManagementService` 维护配置项；`AuditLogService` 负责把登录、用户、用户组、权限、系统设置变更统一写入 `sys_operation_log`。

欢迎页与报表页依赖的聚合数据由 `DashboardService` 和 `ReportService` 提供。`DashboardService` 返回系统统计、滚动公告和最近操作记录。`ReportService` 通过 `OperationLogRepository` 的 `Specification` 查询能力，支持按模块、关键字、时间范围过滤审计日志，因此报表页并不是纯静态页面，而是直接读取真实的后台操作数据。

异常处理集中在 `GlobalExceptionHandler`。参数校验错误返回 `400`，登录失败或未授权返回 `401`，资源不存在返回 `404`，编码或名称冲突返回 `409`。前端所有页面都依赖这套稳定的错误 JSON 来展示提示信息。

测试放在 `backend/src/test/java/com/codebuddy/demo`。`AuthControllerTest` 负责验证登录和 `/api/auth/me`，`UserControllerTest` 负责验证用户 CRUD，`AdminModulesTest` 负责覆盖权限、用户组、系统设置、欢迎页和报表查询接口。所有测试都通过 `@ActiveProfiles("test")` 切到 `application-test.yml`，使用 H2 内存数据库，因此自动化测试不会直接写入远程 MySQL。
