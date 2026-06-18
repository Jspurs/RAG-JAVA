## Why

当前 `RAG-Java` 仓库只有需求文档，还没有 Java 版 Agent 服务骨架与规格基线。参考仓库 `D:\work\projects\RAG` 已经用 Python 落地了同一业务场景，并完成了核心需求和验收链路验证。

本次变更的关键改动点不是业务规则变化，而是技术实现变化：

- 从 Python / FastAPI 服务迁移到 Java / Spring Boot 服务
- 从 Python 生态中的 Agent 实现迁移到 Java 生态中的 LangChain 体系实现
- 保持现有财务问答、知识入库、引用溯源、澄清拒答、多轮追问等业务能力与验收口径不变

同时，本次变更新增以下实施约束：

- 第一阶段不实现 MCP 接口
- 第一阶段知识文档格式仅支持 Markdown
- 尽量避免程序化硬编码规则，凡是适合通过大模型完成的意图判断、分支判断、回答生成与澄清，应优先通过受控 Prompt + 模型调用实现
- Java 版必须以与 Python 版一致的验收标准交付，并提供对应的自动化测试验证

因此需要先在当前仓库建立 OpenSpec 初始化，并定义首个 change，作为后续 Java 版工程实现的唯一规格基线。

## What Changes

- 初始化 `openspec/` 目录结构，建立 Java 版项目的规格管理基线。
- 新建首个 change：`build-java-agent-service`。
- 定义 Java 版 Agent 服务的三类核心能力规格：
  - `agent-runtime`
  - `knowledge-ingestion`
  - `service-interfaces`
- 明确 Java 版实现必须对齐 Python 版项目的需求范围、行为边界与验收标准。
- 明确第一阶段技术选型为 `Spring Boot + LangChain4j + Qdrant + OpenAI-compatible 模型接入`。
- 明确第一阶段不纳入 MCP，仅交付 HTTP 服务接口。

## Capabilities

### New Capabilities

- `agent-runtime`：财务问答 Agent 运行时，负责意图识别、分支路由、检索增强回答、指标计算调用、多轮上下文、澄清与拒答。
- `knowledge-ingestion`：知识文档入库子系统，负责文档导入、结构化切片、向量化、检索索引、增量重建与状态追踪。
- `service-interfaces`：对外服务接口，负责 HTTP API、配置管理与认证扩展入口；MCP 作为后续扩展能力保留。

### Modified Capabilities

无。

## Impact

- 后续代码实现将以 Java 为主，不再沿用 Python 服务代码作为直接运行载体。
- 需要在 Java 工程内建立 Spring Boot 服务骨架、LangChain4j 运行时编排、Qdrant 接入与知识库维护链路。
- 需要对照 `doc/` 中的设计方案和 Python 版验收结果补齐自动化测试与示例数据，并将这些测试作为阶段验收门槛。
