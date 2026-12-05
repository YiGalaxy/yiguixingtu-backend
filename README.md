# 亿轨星途后端

网站内容管理后端，使用 Java 21、Spring Boot、MyBatis-Plus、MySQL 和 Redis。

## 本地运行

需要 JDK 21、Maven 和 Docker Compose。先在本地配置 `.env` 中的数据库及服务密码，然后运行：

```bash
mvn clean package -DskipTests
docker compose up --build
```

网站入口：`http://localhost:8088`。Swagger 文档：`http://localhost:8088/swagger-ui/index.html`。

## 校验

```bash
mvn test
```
