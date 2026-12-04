# 后端开发日志

## 2026-12-04：基础工程里程碑

- 改动：建立 Spring Boot 4.1.0 / Java 21、MyBatis-Plus Boot 4 starter、MySQL、Redis、Flyway、Spring Security、Springdoc、Actuator 和本地/测试配置；添加 Dockerfile、Compose 与 Nginx 基础配置。
- 版本兼容证据：Maven Central 发布元数据确认 MyBatis-Plus `mybatis-plus-spring-boot4-starter` 3.5.19 的 POM 管理 Spring Boot 4.1.0 依赖；Springdoc UI 3.2.1、Flyway core/MySQL 13.13.0 可获取；本机 JDK 21.0.11、Maven 3.9.16。
- 验证：`mvn -B -ntp clean verify` 通过（2 项测试：应用上下文启动、启用后读取 `/v3/api-docs`）；`mvn dependency:tree` 通过。依赖树确认 MyBatis-Plus 3.5.19、MySQL Connector/J 9.7.0、Flyway 13.13.0、Springdoc 3.2.1 与 Spring Boot 4.1.0 编译/测试通过。
- Compose：`docker compose config` 因 Docker Desktop Linux Engine 未启动而无法连接 `dockerDesktopLinuxEngine` named pipe；完整容器启动/健康检查待 Docker Engine 可用后补测。
- 提交：`feat(后端): 建立Spring Boot基础工程与容器配置`。
- 已知边界：尚未实现业务 API、数据库业务表和管理员登录端点；等待前端 Agent 提供并冻结 OpenAPI 契约。
- 下一步：等待前端 OpenAPI 合同冻结，再实现管理员认证和 CMS 业务切片。
