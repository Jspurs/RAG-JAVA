# OpenSpec 初始化

本目录用于维护当前 Java 版财务 Agent 的需求规格、变更提案与实施任务。

当前初始化内容包括：

- `changes/`：待实施与已归档的变更
- `specs/`：当前已落地能力规格，首个 change 实施完成后再归档沉淀

首个 change 为：

- `2026-06-11-build-java-agent-service`

该 change 以 `D:\work\projects\RAG` 中的 Python 版项目为行为参考，要求在 Java / Spring Boot 技术栈下复现相同业务能力与验收口径，并使用 LangChain 体系承载 Agent 编排、模型调用与检索增强问答。
