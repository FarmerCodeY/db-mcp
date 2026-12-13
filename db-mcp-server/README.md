# DB-MCP Server

JDK 21。独立服务与 Starter 内嵌模式二选一；独立模式不需要平台、元数据库、Redis、Python 或 Docker。

## 本机启动

在项目根目录执行：

```powershell
mvn -pl db-mcp-server -am package
cd db-mcp-server
.\start.ps1
```

脚本在没有 DB_MCP_TOKEN 时安全提示输入。请使用密码管理器生成并保存 64 位随机十六进制令牌；服务端与客户端使用同一个值。未设置有效令牌时服务拒绝启动。Ctrl+C 停止服务。空清单也可用于验证连接、发现和工具列表。

## 配置资产

将 assets.example.yml 复制为 assets.yml，使用唯一 UUID，修改真实地址、端口、专用低权限用户和密码环境变量名称。脚本默认读取同目录 assets.yml，也可以 -ConfigFile 指定外部路径。不要在文件中写密码。启动前由密钥管理工具向进程注入对应环境变量，例如 DB_MCP_PASSWORD_DEV；未提供时对应在线诊断被拒绝。修改配置后重启。

直接运行 JAR 的示例（环境变量已设置，当前目录有 assets.yml）：

```bash
java -jar target/db-mcp-server.jar --spring.config.additional-location=file:./assets.yml
```

仅支持本机受信任客户端。单个令牌可读完整清单（最多 100 项），每项一个固定端点。MySQL 远程连接校验证书及主机名；仅 127.0.0.1 允许只加密而不校验证书身份。只提供固定只读检查，不推断主备。

## 客户端

- 类型：Streamable HTTP，URL：http://127.0.0.1:8090/mcp。不是网页或 SSE 专用地址。
- 每次请求添加 Authorization: Bearer <令牌>。尖括号为占位，使用客户端的秘密存储功能，不要提交令牌。不支持仅填写 URL 的客户端或 OAuth 自动登录。
- 初始化后执行 tools/list，调用 list_database_assets（{}）获取 asset_id。其余三个工具传 {"asset_id":"清单中的 UUID"}。
- test_connection 和 get_instance_status 连接真实 MySQL，检查返回的 success、code。get_monitoring_summary 不执行在线查询，没有平台采样，固定返回 monitoring_enabled=false、UNKNOWN。
- 401：令牌缺失或错误；403：检查本机来源、Host 和 Origin；工具拒绝：检查资产 UUID、专用凭据和工具参数。
- 常规测试使用随机端口和临时令牌；PackagedServerIT 仅用于配套的本机 MySQL 测试清单，需显式执行。不要对生产清单执行测试。
