## Context

当前仓库已经完成第一阶段 Java 财务 Agent 服务：

- Spring Boot HTTP 服务可运行
- 已接入真实大模型和真实 Qdrant
- 已有制度问答、指标解释、指标计算、澄清、拒答、多轮追问能力
- 已具备真实集成测试

现阶段缺口是：外部 Agent 无法通过 MCP 标准协议直接消费这些能力。

根据 2026-06-11 查阅的官方资料：

- Codex 支持 MCP servers in both the CLI and the IDE extension
- Codex CLI 支持通过 `codex mcp add --url ...` 注册 `streamable HTTP` MCP server
- Codex CLI 文档明确区分 `stdio` 与 `streamable HTTP`
- Spring AI 官方文档已提供 `Streamable-HTTP MCP Servers` starter，且该传输替代旧 SSE transport

因此，本次设计目标是新增一个“面向 MCP 客户端”的输出层，而不是改写现有业务内核。

## Goals / Non-Goals

**Goals**

- 为当前服务新增可被 MCP 客户端访问的 `Streamable HTTP` 输出接口
- 使现有财务问答与知识库维护能力可通过 MCP 工具方式被发现和调用
- 保持现有 HTTP API 不被破坏
- 以“用户当前 VS Code / Codex 集成可接入并调用成功”为验收标准
- 尽量复用现有 `FinanceAgentService`、`KnowledgeIngestionService` 等领域服务

**Non-Goals**

- 本次 change 不新增新的财务知识域
- 本次 change 不把 MCP 做成 SSE-only 传输
- 本次 change 不要求同时交付完整 OAuth 鉴权体系
- 本次 change 不要求一开始就暴露全部内部能力，首批只暴露最小可用工具集

## Decisions

### 1. 采用 Streamable HTTP MCP，而不是 SSE-only

原因：

- Codex 官方文档已明确支持 `streamable HTTP`
- 用户明确要求不要 SSE
- `streamable HTTP` 更适合作为远程 MCP 服务长期提供

设计约束：

- 交付的 MCP 服务必须能以 URL 方式被注册
- 不以旧式 SSE MCP endpoint 作为主要交付物
- 如底层实现内部使用可选 SSE 机制，也不能把对外协议退化为“SSE-only 才能接”

### 2. 优先用 Spring AI MCP Server 生态，但保留兼容实现策略

优先方案：

- 使用 Spring AI MCP Server Boot Starter 或相关 MCP Java SDK
- 让工具、资源、提示词能力通过 Spring Bean 暴露

原因：

- 与当前 Spring Boot 技术栈自然契合
- 能减少手工实现 MCP 协议细节的风险
- Spring AI 官方已提供 Streamable HTTP MCP Server 支持

兼容策略：

- 若实现阶段发现当前 Spring Boot 2.7 与目标 starter 存在不兼容，允许升级到 Spring Boot 3.x
- 若升级成本过高，也允许直接使用 MCP Java SDK 或协议级实现，但不能改变本 change 的外部协议和验收标准

### 3. MCP 层只做协议适配，不复制业务逻辑

MCP 服务器层应当：

- 把外部 MCP 调用转换为现有领域服务调用
- 复用已有配置、检索、模型调用和会话管理

不得：

- 重新实现一套单独的问答链路
- 让 HTTP 版本与 MCP 版本在业务上分叉

这意味着首批 MCP 工具应直接围绕现有服务建模，例如：

- 财务问答工具
- 知识库导入工具
- 健康检查或服务元信息工具

### 4. 首批以工具为主，资源和提示词按需补充

为了尽快满足 VS Code / Codex 接入验收，首批暴露以 `tools` 为主：

- `finance_chat`
- `knowledge_ingest_markdown`
- `service_health` 或等价能力

资源和提示词是否同时暴露，取决于实现复杂度；但工具发现与调用必须优先完成。

### 5. 验收以当前 VS Code / Codex 可接入并成功调用为准

实现完成后，必须提供至少一条官方兼容的接入路径，满足以下任一真实验收方式：

1. 通过 `codex mcp add --url <server-url>` 注册并在 Codex 会话中调用工具
2. 通过 VS Code 工程级 MCP 配置文件接入 HTTP MCP server，并在 Agent/Codex 集成界面中发现和调用工具

本 change 的验收不以“本地 curl 能打通”作为充分条件，必须包含 MCP 客户端侧的真实调用闭环。

## Architecture

建议增加以下适配层：

1. `mcp` 传输层
   负责 MCP server 初始化、streamable HTTP endpoint、协议协商

2. `mcp` 适配器层
   负责把 MCP tool input/output 映射到当前领域请求/响应

3. 现有领域服务层
   继续由现有 `FinanceAgentService`、`KnowledgeIngestionService` 等承担业务逻辑

## Proposed Tool Surface

### Tool: `finance_chat`

输入建议：

- `query`
- `threadId` 可选

输出建议：

- `answer`
- `intent`
- `metricAction`
- `needsClarification`
- `clarification`
- `refused`
- `refusalReason`
- `citations`
- `traceId`
- `threadId`

### Tool: `knowledge_ingest_markdown`

输入建议：

- `filename`
- `domain`
- `content`

输出建议：

- `documentId`
- `chunkCount`
- `status`
- `message`

### Tool: `service_health`

输入建议：

- 无

输出建议：

- `status`
- `serviceName`
- `transport`

## Risks / Trade-offs

- Spring AI MCP 相关 starter 与当前 Spring Boot 2.7 版本可能存在兼容性风险
  缓解：在实现任务中显式加入版本升级评估与验证步骤

- VS Code 侧不同入口对 MCP 的读取方式可能不同
  缓解：把 Codex CLI URL 注册和 VS Code 配置文件接入都纳入验收说明

- 如果一次暴露过多工具，会增加协议调试复杂度
  缓解：首批仅交付最小工具集

## Migration Plan

1. 新增 MCP change 并固化规格
2. 实现 Streamable HTTP MCP server
3. 将现有业务服务封装为 MCP tools
4. 增加 MCP 集成测试与 VS Code / Codex 接入验收说明
5. 在真实客户端验收通过后归档该 change
