# Codex MCP HTTP 接入说明

本服务当前通过 `Streamable HTTP` 暴露 MCP endpoint:

- URL: `http://127.0.0.1:8000/mcp`
- 传输协议: `Streamable HTTP`
- 非 SSE-only

## 启动服务

先确保当前终端已加载业务依赖的环境变量，例如:

- `LLM_BASE_URL`
- `LLM_API_KEY`
- `QDRANT_URL`
- `QDRANT_API_KEY` 如果你的 Qdrant 开启了鉴权

然后启动:

```powershell
$env:JAVA_HOME='D:\soft\jdk\jdk17'
$env:Path='D:\soft\jdk\jdk17\bin;' + $env:Path
.\mvnw.cmd spring-boot:run
```

## Codex CLI 注册

```powershell
codex mcp add finance-agent-local --url http://127.0.0.1:8000/mcp
codex mcp list
codex mcp get finance-agent-local
```

如果以后不再需要:

```powershell
codex mcp remove finance-agent-local
```

## 当前暴露的工具

- `finance_chat`
- `knowledge_ingest_markdown`
- `service_health`

## VS Code / Codex 验收建议

在当前 VS Code 的 Codex/MCP 配置入口中，添加同一个 `Streamable HTTP` URL:

- `http://127.0.0.1:8000/mcp`

验收时至少检查:

1. 工具列表中能发现 `finance_chat`、`knowledge_ingest_markdown`、`service_health`
2. `service_health` 可成功调用
3. 导入示例 markdown 后，`finance_chat` 可返回真实问答结果
