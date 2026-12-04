# 后端开发日志

## 2026-12-04：基础工程里程碑

- 改动：建立 Spring Boot 4.1.0 / Java 21、MyBatis-Plus Boot 4 starter、MySQL、Redis、Flyway、Spring Security、Springdoc、Actuator 和本地/测试配置；添加 Dockerfile、Compose 与 Nginx 基础配置。
- 版本兼容证据：Maven Central 发布元数据确认 MyBatis-Plus `mybatis-plus-spring-boot4-starter` 3.5.19 的 POM 管理 Spring Boot 4.1.0 依赖；Springdoc UI 3.2.1、Flyway core/MySQL 13.13.0 可获取；本机 JDK 21.0.11、Maven 3.9.16。
- 验证：`mvn -B -ntp clean verify` 通过（2 项测试：应用上下文启动、启用后读取 `/v3/api-docs`）；`mvn dependency:tree` 通过。依赖树确认 MyBatis-Plus 3.5.19、MySQL Connector/J 9.7.0、Flyway 13.13.0、Springdoc 3.2.1 与 Spring Boot 4.1.0 编译/测试通过。
- Compose：`docker compose config` 因 Docker Desktop Linux Engine 未启动而无法连接 `dockerDesktopLinuxEngine` named pipe；完整容器启动/健康检查待 Docker Engine 可用后补测。
- 提交：`feat(后端): 建立Spring Boot基础工程与容器配置`。
- 已知边界：尚未实现业务 API、数据库业务表和管理员登录端点；等待前端 Agent 提供并冻结 OpenAPI 契约。
- 下一步：等待前端 OpenAPI 合同冻结，再实现管理员认证和 CMS 业务切片。

## 2026-12-04：管理员会话与 CSRF 认证切片

- 契约：按 `docs/api/openapi.yaml` 实现 CSRF bootstrap、登录、退出、当前管理员接口；OpenAPI `AdminAuthApi` 接口保留显式 operationId。
- 数据：Flyway V1 创建 `admin_user`，username 唯一；密码只存 BCrypt hash。无默认用户名/密码；只有设置 `ADMIN_BOOTSTRAP_USERNAME` 和 `ADMIN_BOOTSTRAP_PASSWORD` 时，数据库仍为空才创建首个管理员；已存在管理员时跳过。测试凭据只在 test profile 属性中。
- 安全：cookie session，名称 `YIGUI_SESSION`、HttpOnly、SameSite=Lax；`XSRF-TOKEN` Cookie 可由同源前端读取，写请求必须携带 `X-XSRF-TOKEN`。后端 API 对外只允许公开路由、health 和 OpenAPI，其余默认拒绝。
- 验证：`mvn -B -ntp clean verify` 通过（7 项 MockMvc/RANDOM_PORT + H2/Flyway 测试），覆盖 OpenAPI operationId、CSRF Cookie/body、无 CSRF 拒绝、正确凭据和会话访问、错误凭据、匿名 401 JSON、无初始化凭据时不创建用户。
- 已知：认证测试使用内存 SessionRepository 以免依赖外部 Redis；Docker profile 仍由 Spring Session Redis 管理。Compose/真实 MySQL/Redis 运行验证仍待 Docker Engine 启动后执行。
- 提交：待测试确认后提交 `feat(认证): 增加首管理员初始化与CSRF会话登录`。
- 下一步：实现分类/标签与文章持久化切片，严格按冻结 OpenAPI。
