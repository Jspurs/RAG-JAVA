## 1. Spec Baseline

- [x] 1.1 新建 `2026-06-11-add-mcp-streamable-http-interface` change
- [x] 1.2 在 `service-interfaces` 中补充 MCP Streamable HTTP 要求
- [x] 1.3 明确 VS Code / Codex 接入与验收口径

## 2. Dependency And Runtime Strategy

- [x] 2.1 评估当前 Spring Boot 版本与 Spring AI MCP Server 依赖兼容性
- [x] 2.2 在不兼容前提下升级到 Spring Boot 3.x 的最小可行方案
- [x] 2.3 确认最终采用 Spring AI MCP WebMVC starter

## 3. MCP Transport Layer

- [x] 3.1 实现非 SSE-only 的 `Streamable HTTP` MCP server 出口
- [x] 3.2 配置 MCP server 名称、版本与基础元信息
- [x] 3.3 保持现有 HTTP API 可继续独立运行

## 4. MCP Tool Adapters

- [x] 4.1 暴露 `finance_chat` MCP tool，并复用现有问答服务
- [x] 4.2 暴露 `knowledge_ingest_markdown` MCP tool，并复用现有入库服务
- [x] 4.3 暴露 `service_health` 工具用于连通性验证
- [x] 4.4 统一 MCP tool input/output 结构，避免协议层泄漏内部实现细节

## 5. Security And Configuration

- [x] 5.1 明确无鉴权默认模式与后续 Bearer/OAuth 扩展位
- [x] 5.2 通过配置文件管理 MCP endpoint 相关参数
- [x] 5.3 补充最小化 VS Code / Codex 接入配置样例与说明

## 6. Verification

- [x] 6.1 补充 MCP server 启动与协议层自动化测试
- [x] 6.2 补充真实 MCP tool 调用测试
- [ ] 6.3 以当前 VS Code / Codex 集成完成一次真实客户端验收
- [x] 6.4 记录验收步骤，确保他人可重复接入
