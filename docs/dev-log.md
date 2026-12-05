# 后端开发日志

## 2026-12-04：基础工程里程碑

- 改动：建立 Spring Boot 4.1.0 / Java 21、MyBatis-Plus Boot 4 starter、MySQL、Redis、Flyway、Spring Security、Springdoc、Actuator 和本地/测试配置；添加 Dockerfile、Compose 与 Nginx 基础配置。
- 版本兼容证据：Maven Central 发布元数据确认 MyBatis-Plus `mybatis-plus-spring-boot4-starter` 3.5.19 的 POM 管理 Spring Boot 4.1.0 依赖；Springdoc UI 3.2.1、Flyway core/MySQL 13.13.0 可获取；本机 JDK 21.0.11、Maven 3.9.16。
- 验证：`mvn -B -ntp clean verify` 通过（2 项测试：应用上下文启动、启用后读取 `/v3/api-docs`）；`mvn dependency:tree` 通过。依赖树确认 MyBatis-Plus 3.5.19、MySQL Connector/J 9.7.0、Flyway 13.13.0、Springdoc 3.2.1 与 Spring Boot 4.1.0 编译/测试通过。
- Compose：`docker compose config` 因 Docker Desktop Linux Engine 未启动而无法连接 `dockerDesktopLinuxEngine` named pipe；完整容器启动/健康检查待 Docker Engine 可用后补测。
- 提交：`ef31e5e9db7ef97c2b3fe6f929b69ebe069fa569` `feat(后端): 建立Spring Boot基础工程与容器配置`。
- 已知边界：尚未实现业务 API、数据库业务表和管理员登录端点；等待前端 Agent 提供并冻结 OpenAPI 契约。
- 下一步：等待前端 OpenAPI 合同冻结，再实现管理员认证和 CMS 业务切片。

## 2026-12-04：管理员会话与 CSRF 认证切片

- 契约：按 `docs/api/openapi.yaml` 实现 CSRF bootstrap、登录、退出、当前管理员接口；OpenAPI `AdminAuthApi` 接口保留显式 operationId。
- 数据：Flyway V1 创建 `admin_user`，username 唯一；密码只存 BCrypt hash。无默认用户名/密码；只有设置 `ADMIN_BOOTSTRAP_USERNAME` 和 `ADMIN_BOOTSTRAP_PASSWORD` 时，数据库仍为空才创建首个管理员；已存在管理员时跳过。测试凭据只在 test profile 属性中。
- 安全：cookie session，名称 `YIGUI_SESSION`、HttpOnly、SameSite=Lax；`XSRF-TOKEN` Cookie 可由同源前端读取，写请求必须携带 `X-XSRF-TOKEN`。后端 API 对外只允许公开路由、health 和 OpenAPI，其余默认拒绝。
- 验证：`mvn -B -ntp clean verify` 通过（7 项 MockMvc/RANDOM_PORT + H2/Flyway 测试），覆盖 OpenAPI operationId、CSRF Cookie/body、无 CSRF 拒绝、正确凭据和会话访问、错误凭据、匿名 401 JSON、无初始化凭据时不创建用户。
- 已知：认证测试使用内存 SessionRepository 以免依赖外部 Redis；Docker profile 仍由 Spring Session Redis 管理。Compose/真实 MySQL/Redis 运行验证仍待 Docker Engine 启动后执行。
- 提交：`02c8150efb2d89694b3874422034d099bc066abd` `feat(认证): 增加首管理员初始化与CSRF会话登录`。
- 下一步：实现分类/标签与文章持久化切片，严格按冻结 OpenAPI。

## 2026-12-04：分类与标签切片

- 改动：增加 Flyway V2 分类/标签表、DTO、Mapper、Service 接口/实现、Controller API 接口/实现；实现公开启用分类列表以及管理端分类/标签 CRUD、slug 唯一校验、分类排序和禁用过滤。Mapper 扫描范围收窄到 mapper 包，避免把 Service 接口错误注册为 Mapper。
- 删除保护：Service 将数据库外键引用冲突映射为 409。文章表将在下一切片加入；被文章引用分类/标签的真实 MySQL 外键删除验证待文章表落地后一并补足。
- 验证：`mvn -B -ntp clean verify` 通过（8 项测试）；新增 taxonomy API 测试覆盖创建/更新/删除分类标签、重复 slug 冲突、公开分类排序与禁用过滤。H2 验证 Flyway V1/V2；真实 MySQL/Redis/Compose 因 Docker Engine 未启动待后续验证。
- 提交：`a54db17555c5155a77c508f330b2a9872b9aee17` `feat(内容): 增加分类标签管理与公开分类接口`。
- 下一步：文章表、标签关联、草稿/发布/撤回、后台与公开列表/详情。

## 2026-12-04：文章管理与公开阅读切片

- 契约：按 `docs/api/openapi.yaml` 实现公开文章分页/详情和后台文章列表、创建、编辑、删除、状态更新；后台文章 DTO 包含 `categoryId`、`tagIds`、`coverMediaId`，对应前端契约追加字段。
- 数据：Flyway V3 创建文章、文章标签关系和媒体元数据表，分类/标签/封面均以外键关联；文章删除级联清理标签关系，分类与标签仍被引用时拒绝删除。
- 行为：支持分类、关键词、阅读时长、排序、精选筛选和分页；仅已发布且公开、到发布时间的文章出现在公开列表和详情；支持草稿、发布、撤回/归档状态流转和 slug 冲突检查。
- 验证：`mvn -B -ntp clean verify` 通过（9 项测试）；新增随机端口 HTTP 集成测试覆盖分页/筛选、草稿隔离、文章创建/更新/发布/撤回/删除、关系恢复及分类/标签外键冲突 409。H2/MySQL mode 验证 Flyway V1-V3；真实 MySQL/Redis 运行验证仍待 Docker Engine 可用后补测。
- 提交：`b55069f87165a5c2ca46932b3724f0cf3ca6dd6c` `feat(文章): 增加文章管理与公开阅读接口`。
- 下一步：实现媒体上传、存储路径安全校验、元数据管理和封面引用删除保护。

## 2026-12-04：媒体库与图片上传切片

- 契约：按 `docs/api/openapi.yaml` 实现媒体分页查询、multipart 上传和删除接口。
- 存储：图片写入 `UPLOAD_DIR` 配置目录（默认 `./data/media`），容器卷持久化到 `/var/lib/yiguixingtu/media`，Nginx 通过 `/media/` 提供只读访问；数据库只存随机存储键和原始文件元数据。
- 校验：默认最多 10 MiB；仅允许 PNG/JPEG/GIF/WebP，校验文件签名与 multipart MIME 一致，PNG/JPEG/GIF 另经 ImageIO 解码；原始文件名只作为展示元数据，不参与存储路径。使用 UUID 文件名并限制路径解析必须留在存储根目录内。
- 删除保护：文章封面引用媒体时返回 409；外键约束作最后保护。文章删除后允许删除媒体记录和文件。
- 验证：`mvn -B -ntp clean verify` 通过（9 项测试）；测试覆盖真实 HTTP multipart 上传、媒体分页、封面引用冲突与解除引用后删除流程。真实 Docker/MySQL/Redis 验证由集成环境启动后补测。
- 提交：`3625bd65624f0ed3e7b79ead6740b8df6df2c1d1` `feat(媒体): 增加安全图片上传与媒体库接口`。
- 下一步：实现留言/评论管理、站点配置和仪表盘统计。

## 2026-12-04：访客评论与留言审核切片

- 契约：按 `docs/api/openapi.yaml` 实现公开评论查询/提交、访客留言和联系消息提交，以及后台评论审核、消息筛选和处理状态/备注更新。
- 数据与隐私：Flyway V4 增加评论和消息表；新评论默认 pending，公开只返回已审核评论且要求对应文章仍公开发布；管理列表独立返回审核状态和联系信息。访客消息使用 `guestbook` / `contact` 独立来源筛选。
- 限流：按来源和代理传入的 `X-Real-IP` 进行进程内每分钟 5 次提交限制，超限返回 429。此限流目前为单实例实现，多副本生产环境需迁移到 Redis 共享计数。
- 验证：`mvn -B -ntp clean verify` 通过（9 项测试）；端到端测试覆盖仅带 CSRF token 的匿名访客提交评论/留言、评论等待审核时对公开端隐藏、审核通过后公开出现、留言两种来源隔离筛选和消息状态/备注更新。
- 提交：`c5752a42480c8c732164c06977431241675aed05` `feat(互动): 增加评论留言提交与后台审核`。
- 下一步：仪表盘真实统计和可编辑站点配置。

## 2026-12-04：站点设置与仪表盘切片

- 契约：按 `docs/api/openapi.yaml` 实现公开站点配置、后台配置读取/更新和后台仪表盘统计；站点配置使用单例 JSON 文档保留契约中的可扩展字段。
- 公开过滤：关闭的社交链接、页脚链接、图库项和角色项不返回；精选文章只返回已公开发布的 slug，并向图库/角色资源补充可直接访问的 `/media/` URL。媒体删除会检查文章封面和站点 JSON 配置引用，仍被引用时返回 409。
- 验证：`mvn -B -ntp clean verify` 通过（9 项测试）；覆盖仪表盘真实计数、配置写入和公开端过滤禁用项、媒体被图库引用时拒绝删除以及清除引用后删除成功。H2/MySQL mode 完成 Flyway V1-V5 测试；生产 MySQL/Redis 运行待 Compose 实测。
- 提交：`6feee5d316108fcf58a97446b50361983e654edd` `feat(站点): 增加站点配置和仪表盘统计`。
- Docker：因容器内 Maven 仓库访问慢，Dockerfile 改为仅用 JRE 运行宿主机预构建 JAR；`.dockerignore` 只允许该 JAR 进入构建上下文。Compose 前先执行 `mvn -B -ntp clean package -DskipTests`。`docker compose --env-file .env.example config --quiet` 通过；容器镜像拉取及服务启动、MySQL/Redis 健康检查仍待集成环境运行验证。
- 后续提交：`1e9d1bf5f433602a22c3acec4f2707f5c7609352` 部署文档/构建上下文，`ec6f84926ca15ebdd32d8144b73b0fd32412eed8` 匿名访客测试，`7e955c2f8e94d5c661c1e5c87f58e19659093457` Swagger 代理及复合主键 Mapper 修复，`f0409cae229799d284a8557d0eb7dd5042a224c1` 空分类/封面草稿修复与真实同源验收。
- OpenAPI：后端 `docs/api/openapi.yaml` 与前端 `D:/Project/yiguixingtu-frontend/docs/api/openapi.yaml` SHA-256 均为 `2DA3BD8340E5B6242C420C4FA3CA755D25C3AF40F2BBB6B8B4459D025FB55EBA`。
- 后续提交：部署文档与 Docker 忽略规则 `1e9d1bf5f433602a22c3acec4f2707f5c7609352`；匿名访客提交测试 `ec6f84926ca15ebdd32d8144b73b0fd32412eed8`。
- 下一步：完善 Swagger 同源访问、集成错误诊断并完成运行验收。

## 2026-12-04：Swagger 部署代理与集成问题诊断

- Swagger：docker profile 显式启用 Springdoc API 文档和 UI；Nginx 将 `/swagger-ui.html`、`/swagger-ui/`、`/v3/api-docs`、`/v3/api-docs/` 代理到后端；Spring Security 公开文档和 UI 路由。
- Mapper 警告：`post_tag` 使用复合主键，MyBatis-Plus `@TableId` 不支持真实复合键。将该 Mapper 改为显式 SQL 方法，保留数据库 `(post_id, tag_id)` 复合主键并消除“找不到主键”误警告。
- 错误诊断：未处理 API 异常现写入 traceId 和完整异常栈到后端日志，响应仍不泄露内部错误细节。
- 验证：`mvn -B -ntp clean verify` 通过（9 tests）；随后 `docker compose up -d --build backend nginx` 成功，MySQL 和 Redis healthy，backend healthy。经 Nginx 同源探测：`/v3/api-docs` 200 `application/json`，`/v3/api-docs/swagger-config` 200 `application/json`，`/swagger-ui/index.html` 200 `text/html`，`/swagger-ui.html` 200 `text/html`。
- 集成故障：最小草稿因 `loadRelations` 在空分类/封面 Map 上用 null ID 查找而触发 NPE；已改为 null ID 不查关系 Map，并加入无分类/封面的文章创建回归测试。服务端未处理异常现保留 traceId 和完整栈日志。
- 真实同源验收：经 Nginx 完成 CSRF、管理员登录、`/auth/me`、仪表盘、无分类/封面草稿创建、草稿公开详情 404、发布详情 200、归档后 404、测试文章清理。Swagger UI、CSS/JS、`/v3/api-docs/swagger-config` 与 OpenAPI JSON 全部经 Nginx 返回 200 且 Content-Type 正确；Compose 的 backend、MySQL、Redis、Nginx 四个服务均 healthy。
- Docker Compose `config --quiet`、宿主机全量 `mvn -B -ntp clean verify`（9 tests）和容器 V1-V5 迁移已通过；PostTag 复合主键启动警告已消失。管理员 bootstrap 未设置时会打印提示日志，这是预期安全行为，不创建默认管理员。

## 2026-12-05：图片访问权限与站点链接验证

- 媒体文件权限：POSIX 环境下，上传原子移动前设置为 `rw-r--r--`，确保 Nginx 的只读媒体卷可提供图片，同时应用用户仍是唯一写入者；非 POSIX 文件系统跳过 POSIX 属性操作。
- 站点链接契约：允许 `facebook` 社交平台；`/api/admin/site-settings` 会为图库和首页角色图片补充媒体访问 URL，便于独立管理端选择器预览。
- 验证：`mvn -B -ntp clean verify` 9 项测试全通过；H2 校验新上传文件权限断言和后台图库 GET URL。Docker Compose 实测图片上传后 Nginx `/media/` 返回 200；Facebook 链接公开过滤和图库访问 URL 均通过。
- 功能提交：图片权限与回归断言 `049bd91267d9b79381c10cdd3eb1231483876c8c`；后台媒体 URL、Facebook 平台与契约测试 `466a80449d03b389b86497246e4b2fbfcc3a0669`。
- 前端对应提交：社交链接 `a1f6f7e6dcc3df22fddb79d2dbc245d3f51771ad`；图片墙 `1f1c026e56e0970676ebcbfd56e8fe3f380f7c17`；编辑器 `2985fe69f402114b74b3cf4af9c19a804f3e47cb`；动画 `5e2f35d79b29e51757985fd7c14b0c2ba2efcfe8`。两端 OpenAPI SHA-256：`BF130546E5512E4591A179BC8AF8E44C5AEB9150CFFDDE4C1F9A78815AFA285D`。

## 2026-12-04：标签管理字段补齐

- 契约：前端契约提交 `6ce2d3a8181d8e666da6a2cdcc38297397393a92` 增加 Tag DTO/Write 的 `description`、`sortOrder`、`enabled`。后端同步副本后 SHA-256 与前端一致：`688005844E275FA7C9C8BD570CE6B853708799E2F15CB36D014F06F796369E03`。
- 数据：Flyway V6 为 `tag` 增加 description（默认空字符串）、sort_order（默认 0）、enabled（默认 true），既有标签安全回填为启用状态。
- 行为：后台标签新增/更新/查询持久化完整字段并按 sortOrder、id 排序；公开文章列表和详情只返回已启用标签，显示标签也按 sortOrder、id 排列；后台文章仍保留已禁用关联供编辑。
- 验证：`mvn -B -ntp clean verify` 通过（9 项测试），覆盖字段读写、默认值、标签排序、禁用标签公开过滤及后台保留；Docker Compose 重建后 backend healthy，真实 MySQL 成功应用 V6。
- 提交：`fb83531c914de136bac02cc8c1c7a755c2e91cca` `feat(标签): 补齐标签描述排序与启用管理`。

## 2026-12-05：精选文章顺序与固定首页人物配置清理

- 站点配置中的首页人物立绘为固定前端素材，不再作为站点可配内容。公开和后台配置响应移除旧 heroCharacters 字段；保存时忽略历史字段并清除其媒体引用保护。OpenAPI 删除已废弃的 HeroCharacter schema。
- 首页精选文章从站点配置读取 slug 时，按管理员保存顺序过滤仍公开发布的文章，避免数据库返回顺序改变首页排序。
- 验证：mvn -B -ntp clean verify 通过，9 项测试全通过；集成测试验证历史 heroCharacters 不出现在公开/管理响应，选择 slug 保持有效。
- 前端对应提交：`d2b5768cf050a7d7b1522fb482a555b130906245`；后端提交：`b54f4c4d4c1f39da2076a17110cc9cc7fa595998` `fix(站点): 清理固定首页角色配置并保持精选顺序`。OpenAPI SHA-256：`A2E9197AAF88635DDCD1F77DEDCEE9F4BC528522BC19C44756DFA4D32F0487B0`。

## 2026-12-05：管理员会话延长

- 管理员 Servlet Session 与 Redis Session 统一有效期延长到 14 天；返回的 `YIGUI_SESSION` 使用 HttpOnly、SameSite=Lax，并配置 14 天 Max-Age。登录仍使用原有 CSRF 校验、会话 ID 轮换及安全退出流程。
- 验证：`mvn -B -ntp clean verify` 9 项测试通过；登录集成测试检查会话 Cookie 的 HttpOnly 和 `Max-Age=1209600`。
- 前端对应提交：`063b3edf252b2a90c13d474741ef5c864c947280` `feat(后台): 优化操作提示与管理员会话体验`。
- 后端提交：`3499196cd95043e5aeefcba06c3e0068adb62272` `fix(认证): 延长管理员会话并持久化登录Cookie`。
