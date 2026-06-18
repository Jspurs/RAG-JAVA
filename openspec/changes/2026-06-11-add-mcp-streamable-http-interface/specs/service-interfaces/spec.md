## MODIFIED Requirements

### Requirement: 系统必须在现有 HTTP API 之外提供 MCP Streamable HTTP 接口
系统 MUST 在保留现有 HTTP 问答与知识库维护接口的同时，新增一个可供外部 Agent 消费的 MCP Server 输出接口；该接口的主要传输方式必须是 `Streamable HTTP`，而不是仅支持传统 SSE 的 MCP 实现。

#### Scenario: 通过 URL 注册 MCP Server
- **WHEN** 外部客户端需要把当前 Java 服务注册为一个远程 MCP server
- **THEN** 系统必须提供一个可通过 URL 访问的 MCP Streamable HTTP 入口

#### Scenario: 不破坏现有 HTTP API
- **WHEN** 系统新增 MCP Streamable HTTP 出口后
- **THEN** 现有 `/v1/chat`、`/v1/knowledge/ingest` 和健康检查等 HTTP 接口必须继续可用

#### Scenario: 不交付 SSE-only 方案
- **WHEN** 实现阶段选择 MCP 传输方式
- **THEN** 系统不得只交付一个必须依赖 SSE 的旧式 MCP endpoint 作为唯一可用出口

### Requirement: 系统必须通过 MCP 工具暴露现有核心业务能力
系统 MUST 将当前服务的核心能力以 MCP tool 的形式对外暴露，并优先复用现有领域服务，而不是重新实现独立业务逻辑。

#### Scenario: 通过 MCP 调用财务问答能力
- **WHEN** MCP 客户端调用财务问答工具并传入 `query`
- **THEN** 系统必须复用现有问答链路返回结构化结果，至少包含答案、意图、澄清/拒答状态和引用信息

#### Scenario: 通过 MCP 调用知识库导入能力
- **WHEN** MCP 客户端调用 Markdown 知识库导入工具
- **THEN** 系统必须复用现有知识库入库链路返回文档标识、切片数量、状态和消息

#### Scenario: 工具层不复制业务实现
- **WHEN** 实现 MCP tool 时
- **THEN** 系统必须通过适配层调用现有领域服务，而不得复制一套平行的业务问答或入库逻辑

### Requirement: 系统必须可被当前 Codex / VS Code MCP 配置方式接入
系统 MUST 满足当前官方支持的 Codex Streamable HTTP MCP 接入方式，使用户能够从其当前 VS Code / Codex 集成环境中完成真实接入与调用。

#### Scenario: 通过 Codex CLI 注册 Streamable HTTP MCP server
- **WHEN** 用户执行 `codex mcp add <name> --url <server-url>`
- **THEN** 系统必须能够作为一个可连接的 Streamable HTTP MCP server 被成功注册和调用

#### Scenario: 通过 VS Code 工程级 MCP 配置接入
- **WHEN** 用户在 VS Code 工程配置中以 HTTP 类型声明当前 MCP server
- **THEN** 系统必须能够被发现、启用并在 Agent / Codex 集成界面中实际调用至少一个工具

#### Scenario: 验收以真实客户端调用闭环为准
- **WHEN** 评估本 change 是否完成
- **THEN** 不能仅以服务启动成功或手工 HTTP 请求成功作为充分条件，而必须包含一次真实 MCP 客户端侧工具发现与调用闭环

### Requirement: 系统必须为 MCP 接口预留认证扩展位
系统 MUST 允许第一阶段在受控环境下以无认证方式运行 MCP Streamable HTTP 接口，但必须为后续 Bearer Token 或 OAuth 扩展保留清晰接入点。

#### Scenario: 第一阶段内网无认证运行
- **WHEN** 当前环境仅用于本地开发或内网验证
- **THEN** 系统可以允许无认证访问 MCP 接口

#### Scenario: 后续接入 Bearer Token 或 OAuth
- **WHEN** 后续版本要求为远程 MCP server 增加认证能力
- **THEN** 系统必须能够在不重写 MCP 工具层和核心业务层的前提下增加认证校验
