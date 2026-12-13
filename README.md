# DB-MCP

JDK 21 / Maven。独立构建：在本目录运行 mvn install。当前版本 0.1.0-SNAPSHOT，仅安装到本地 Maven 仓库，未发布。运行测试不需要启动宿主或数据库。

## 独立启动（不依赖其他应用）

从根目录执行 mvn -pl db-mcp-server -am package。进入 db-mcp-server 目录，运行 .\start.ps1，或在已设置 DB_MCP_TOKEN 的终端运行 java -jar target/db-mcp-server.jar。仅监听 http://127.0.0.1:8090/mcp。客户端必须支持 Streamable HTTP 和自定义 Authorization: Bearer 请求头。详见 [独立运行指南](db-mcp-server/README.md)。

## 模块和包结构

- db-mcp-server：可执行 Spring Boot 应用，使用本地资产清单和独立身份，不需要在嵌入模式启动。

- db-mcp-core：纯 Java 的接口、网关、工具、注册中心及数据模型。
- db-mcp-mysql：MySQL JDBC 适配器，依赖 core。
- db-mcp-spring-boot-starter：自动发现适配器，注册工具和可选 HTTP 服务，依赖 core，不绑定数据库驱动。

核心基包为 `com.young.dbmcp`。旧版根包类型已迁入以下子包，Java 使用方须更新 import 并重新构建；MCP 和 REST 报文不变。

| 子包 | 类型 |
|---|---|
| api | DatabaseMcp |
| gateway | DefaultDatabaseMcp |
| adapter | DatabaseAdapter |
| registry | ToolRegistry、DatabaseAdapterRegistry |
| provider | AssetProvider、TargetProvider |
| tool | DatabaseTool、MetadataTool |
| tool.impl | ListAssetsTool、MonitoringSummaryTool、LiveDiagnosticTool |
| model | ConnectionTarget、DiagnosticResult、McpToolSummary |
| security | AccessPolicy |
| exception | UnknownToolException |

## Java 调用

引入 com.young.dbmcp:db-mcp-core:0.1.0-SNAPSHOT。核心只依赖 JDK。宿主实现 AssetProvider.list() 及 get(UUID)，提供脱敏资产和最近 TCP 快照；AccessPolicy.requireRead(Principal) 在无权读取全部资产时必须抛异常。完整可运行示例见 db-mcp-core/src/test/java/com/young/dbmcp/StandaloneTest.java。

```java
import com.young.dbmcp.api.DatabaseMcp;
import java.util.Map;

// 在业务方法中调用
DatabaseMcp mcp = DatabaseMcp.create(provider, policy);
var tools = mcp.catalog(actor);
var assets = mcp.call(actor, "list_database_assets", Map.of());
var status = mcp.call(actor, "get_monitoring_summary", Map.of("asset_id", id.toString()));
```

## Spring Boot 3.5 Servlet 宿主

```xml
<dependency>
    <groupId>com.young.dbmcp</groupId>
    <artifactId>db-mcp-spring-boot-starter</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

1. 注册 AssetProvider 和 AccessPolicy Bean。设置 db-mcp.enabled=true，构造器注入 DatabaseMcp。不要把来自请求体的用户名当作已认证的 Principal。
2. 仅需要 Java 调用时无需开启 HTTP。要对 MCP 客户端提供 Streamable HTTP，额外配置 db-mcp.http.enabled=true；入口为宿主上下文下的 /mcp。需由宿主安全链先完成认证、Host/Origin 限制、会话 CSRF 等校验，并提供请求 Principal。无独立端口或子进程。
3. 可注册额外 MetadataTool Bean，名称须唯一；只注册可信、只读、可由同一授权范围访问的工具。当前仅支持 {} 或单一 asset_id UUID，不开放任意 SQL。

工具返回最多 100 项，快照来源 TCP_SNAPSHOT，不代表实际复制状态。访问策略是整个资产清单级别，未实现按租户隔离。不要直接将开发端点暴露到公网。

## L1 实时诊断

在宿主引入 com.young.dbmcp:db-mcp-mysql:0.1.0-SNAPSHOT，注册 MySqlAdapter 和 TargetProvider 两个 Bean。Starter 收集 DatabaseAdapter Bean，按去除首尾空白、转为大写的引擎名唯一注册。不存在 TargetProvider 时不添加 L1 工具。提供了 TargetProvider 但没有任何适配器时启动失败。

TargetProvider.authorizeAndResolve(actor, tool, assetId) 必须校验操作者与目标授权、绑定资产及可信地址，最后才读取只读凭据并构造 ConnectionTarget。不要接受来自 MCP 的地址、SQL、密码或 JDBC URL。普通 Java 调用及注册示例见 db-mcp-mysql/src/test/java/com/young/dbmcp/mysql/MySqlLiveIT.java。

- test_connection：登录并查询 SELECT 1。
- get_instance_status：返回版本、server_uuid、端口及两项只读标志。两者均只接收 asset_id UUID。
- 返回 DiagnosticResult，检查 success 和 code，不要将 RPC 成功等同于数据库正常。最多 4 个并发检查/适配器；连接、socket 读取、查询超时分别为 3、5、3 秒。每次单独建立并释放连接。
- 使用只有连接权限的检查账号。127.0.0.1 强制加密但不验证证书身份，仅适合本地测试。其他目标要求 VERIFY_IDENTITY，需 JVM 信任 CA 且名称匹配证书。当前目标支持 DNS 名及 IPv4，不支持 IPv6。
- 本地可选集成测试：临时 MySQL 暴露在 127.0.0.1，用户名 mcp_check，配置 DBMCP_TEST_PORT、DBMCP_TEST_PASSWORD 后运行 mvn -pl db-mcp-mysql -am -Dtest=MySqlLiveIT "-Dsurefire.failIfNoSpecifiedTests=false" test。测试断言数据库内部端口为 3306。
