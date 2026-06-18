## Why

当前 Java 版财务 Agent 已经具备 HTTP 服务、真实模型调用、真实 Qdrant 检索和自动化验收测试，但还不能作为 MCP Server 被外部 Agent 直接消费。

下一阶段目标不是新增业务知识能力，而是把现有能力以 MCP 方式提供出去，满足以下新增约束：

- 传输方式必须是 `Streamable HTTP`，不采用传统 SSE-only 方案
- 优先兼容当前可被 Codex / VS Code Agent 侧接入的 MCP HTTP 配置方式
- 以“能在用户当前 VS Code 环境中被接入并实际调用”为验收标准
- 尽量复用现有 Spring Boot 服务和领域服务，不重新实现一套平行业务逻辑

根据 2026-06-11 查阅的官方文档，Codex CLI 与 IDE extension 支持 `streamable HTTP` MCP server，Codex CLI 可通过 `codex mcp add --url ...` 注册，VS Code 侧也支持基于 HTTP URL 的 MCP 配置。因此，需要为当前仓库新增一个独立 change，明确 MCP 输出接口的交付边界、协议要求与验收口径。

## What Changes

- 为当前 Java Agent 服务新增一个可对外暴露的 MCP Server 接口层
- 传输协议采用 `Streamable HTTP MCP`，不交付 SSE-only MCP 方案
- MCP 工具、资源或提示词能力优先映射现有财务问答和知识库维护能力
- 明确 VS Code / Codex 接入方式、配置样例与验收流程
- 约束实现优先复用现有 Spring Boot 业务服务，避免重复业务实现

## Capabilities

### New Capabilities

- `service-interfaces`: 在现有 HTTP API 之外，新增对外的 MCP Streamable HTTP 接口能力

### Modified Capabilities

- `service-interfaces`: 从“仅 HTTP 服务接口”扩展为“HTTP API + MCP Streamable HTTP”双出口

## Impact

- 后续实现阶段需要评估并引入 Spring AI MCP Server starter 或等价 Java MCP 组件
- 可能需要为兼容 Spring AI MCP 相关 starter 评估 Spring Boot 版本升级路径
- 需要补充面向 MCP 客户端的集成验收，重点验证 VS Code / Codex 侧接入成功、工具可发现、工具可调用
