# 财务 Agent 服务

本项目是基于 OpenSpec `build-agent-service` 变更实现的 Python 后端 Agent 服务，当前包含：

- FastAPI HTTP 服务
- 独立 Qdrant 向量库接入
- 轻量会话存储
- 指标计算 tool 骨架
- 知识入库接口
- MCP 服务入口

## 环境要求

- Windows / PowerShell
- Python 3.11+
- Docker
- 可访问的 DashScope OpenAI-compatible 模型接口
- 独立 Qdrant 服务

## 安装依赖

推荐使用虚拟环境和 editable 安装：

```powershell
python -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install --upgrade pip
python -m pip install setuptools wheel
pip install -e .[dev] --no-build-isolation
```

## Qdrant 启动

建议挂载到项目本地目录，便于保留向量数据：

```powershell
docker run -d --name qdrant `
  -p 6333:6333 `
  -p 6334:6334 `
  -v D:\work\projects\RAG\.data\qdrant:/qdrant/storage `
  qdrant/qdrant
```

Qdrant 连通性检查：

```powershell
Invoke-RestMethod http://127.0.0.1:6333
```

如果你之前已经用旧版本启动过服务，旧的 collection 可能还是占位向量的 8 维。当前代码会在启动或入库时自动校验维度，不一致时重建 collection。

## 环境变量

先复制模板：

```powershell
Copy-Item .env.example .env
```

然后按实际情况填写 `.env`，重点确认：

- `LLM_BASE_URL`
- `LLM_API_KEY`
- `LLM_CHAT_MODEL`
- `LLM_EMBEDDING_MODEL`
- `LLM_RERANK_MODEL`
- `CHAT_POLICY_TEMPERATURE`
- `CHAT_POLICY_MAX_TOKENS`
- `CHAT_POLICY_TOP_P`
- `CHAT_POLICY_PRESENCE_PENALTY`
- `CHAT_POLICY_STOP_SEQUENCES`
- `CHAT_METRIC_TEMPERATURE`
- `CHAT_METRIC_MAX_TOKENS`
- `CHAT_METRIC_TOP_P`
- `CHAT_METRIC_PRESENCE_PENALTY`
- `CHAT_METRIC_STOP_SEQUENCES`
- `QDRANT_URL`

## 代理说明

如果本机设置了 `HTTP_PROXY` / `HTTPS_PROXY`，本地 `127.0.0.1` 请求也可能被代理，导致：

- 访问本机 Qdrant 失败
- 访问本机 FastAPI 服务失败

项目代码已经补充本地 no-proxy 处理；如果你自己写测试脚本，建议显式关闭环境代理：

```python
import httpx

with httpx.Client(trust_env=False) as client:
    resp = client.get("http://127.0.0.1:8000/healthz")
    print(resp.status_code, resp.text)
```

## 启动服务

```powershell
uvicorn finance_agent_service.main:app --app-dir src --host 127.0.0.1 --port 8000
```

如果在 PyCharm 调试，建议也使用同一组参数；Windows 下调试时先不要带 `--reload`。

如果你刚更新过代码，但本地接口返回结果和预期不一致，先停止旧进程再重新启动服务。否则你测到的可能还是旧版本代码。

## PyCharm 调试

推荐直接把项目根目录 `D:\work\projects\RAG` 作为 PyCharm 项目打开。

### 1. 配置解释器

- 打开 `设置 -> Python -> 解释器`
- 选择项目虚拟环境解释器：
  `D:\work\projects\RAG\.venv\Scripts\python.exe`

### 2. 新建运行/调试配置

- 打开 `运行 -> 编辑配置`
- 新建一个 `Python`
- 名称可设为：`finance-agent-api`
- 运行类型选择：`Module name`
- `Module name` 填：
  `uvicorn`
- `Parameters` 填：
  `finance_agent_service.main:app --app-dir src --host 127.0.0.1 --port 8000`
- `Working directory` 填：
  `D:\work\projects\RAG`

Windows 下用 PyCharm 调试时，先不要加 `--reload`，否则调试器和热重载子进程可能互相干扰。

### 3. 怎么下断点

- 在这些位置下断点最有价值：
  - [src/finance_agent_service/runtime/agent_service.py](D:/work/projects/RAG/src/finance_agent_service/runtime/agent_service.py)
  - [src/finance_agent_service/runtime/prompts.py](D:/work/projects/RAG/src/finance_agent_service/runtime/prompts.py)
  - [src/finance_agent_service/infrastructure/model_clients.py](D:/work/projects/RAG/src/finance_agent_service/infrastructure/model_clients.py)
- 点击行号左侧加断点
- 用 `Debug` 启动
- 再执行 README 下面的接口测试命令，断点就会命中

## 最终测试命令

以下命令是我在当前仓库内实际执行过的，建议按顺序验证。

### 1. 单元测试

```powershell
.\.venv\Scripts\python.exe -m pytest
```

### 2. Qdrant 健康检查

```powershell
@'
import httpx

with httpx.Client(trust_env=False, timeout=10.0) as client:
    resp = client.get("http://127.0.0.1:6333")
    print(resp.status_code)
    print(resp.text)
'@ | .\.venv\Scripts\python.exe -
```

### 3. 服务健康检查

```powershell
@'
import httpx

with httpx.Client(trust_env=False, timeout=10.0) as client:
    resp = client.get("http://127.0.0.1:8000/healthz")
    print(resp.status_code)
    print(resp.text)
'@ | .\.venv\Scripts\python.exe -
```

### 4. 聊天接口测试

```powershell
@'
import httpx

payload = {
    "query": "上海出差，主管级员工住宿标准是多少？"
}
with httpx.Client(trust_env=False, timeout=30.0) as client:
    resp = client.post("http://127.0.0.1:8000/v1/chat", json=payload)
    print(resp.status_code)
    print(resp.text)
'@ | .\.venv\Scripts\python.exe -
```

### 5. 指标解释接口测试

```powershell
@'
import httpx

payload = {
    "query": "毛利率的定义和公式是什么？"
}
with httpx.Client(trust_env=False, timeout=30.0) as client:
    resp = client.post("http://127.0.0.1:8000/v1/chat", json=payload)
    print(resp.status_code)
    print(resp.text)
'@ | .\.venv\Scripts\python.exe -
```

### 6. 指标计算接口测试

```powershell
@'
import httpx

payload = {
    "query": "营业收入 100 万，营业成本 62 万，毛利率是多少？"
}
with httpx.Client(trust_env=False, timeout=30.0) as client:
    resp = client.post("http://127.0.0.1:8000/v1/chat", json=payload)
    print(resp.status_code)
    print(resp.text)
'@ | .\.venv\Scripts\python.exe -
```

### 7. 知识入库接口测试

```powershell
@'
from pathlib import Path
import httpx

sample = next(Path("doc").rglob("01_*.md"), None)
print(sample)
if sample is None:
    raise SystemExit("未找到样例文档")

content = sample.read_text(encoding="utf-8")
payload = {
    "filename": sample.name,
    "domain": "policy_flow",
    "content": content,
}
with httpx.Client(trust_env=False, timeout=30.0) as client:
    resp = client.post("http://127.0.0.1:8000/v1/knowledge/ingest", json=payload)
    print(resp.status_code)
    print(resp.text)
'@ | .\.venv\Scripts\python.exe -
```

## 当前验证结果

这是我刚刚在当前项目内实际跑出来的结果：

- `pytest`：通过，`13 passed`
- `Qdrant`：通过，返回 `200`
- `/healthz`：通过，返回 `200` 和 `{"status":"ok"}`
- 知识入库：真实环境验证通过，制度文档成功写入 `policy_flow` collection
- 制度问答：在最新代码下会走“检索 -> prompt -> qwen3.5-flash -> 回答”，模型失败时会降级到模板回答
- 指标解释：在最新代码下会走“检索 -> prompt -> qwen3.5-flash -> 回答”，模型失败时会降级到模板回答
- 指标计算：继续由独立 calculation tool 输出结果，不交给 LLM 自由计算

这说明：

- 当前“环境和基础服务”已经具备
- 当前“核心业务链路”已经打通
- 后续可继续增强回答生成质量、重建接口和更细粒度的检索策略

## 当前聊天生成链路

当前版本已经区分两类聊天生成配置：

- 制度问答：`CHAT_POLICY_*`
- 指标解释：`CHAT_METRIC_*`

当前支持的 chat 参数包括：

- `temperature`
- `max_tokens`
- `top_p`
- `presence_penalty`
- `stop sequences`

其中 `STOP_SEQUENCES` 使用 `||` 作为分隔符，例如：

```env
CHAT_POLICY_STOP_SEQUENCES=制度结束||来源结束
CHAT_METRIC_STOP_SEQUENCES=指标结束
```

prompt 模块位置：

- [src/finance_agent_service/runtime/prompts.py](D:/work/projects/RAG/src/finance_agent_service/runtime/prompts.py)

聊天模型客户端位置：

- [src/finance_agent_service/infrastructure/model_clients.py](D:/work/projects/RAG/src/finance_agent_service/infrastructure/model_clients.py)

## 当前意图识别链路

当前版本的意图识别已经不是纯关键词硬判断，而是：

- 顶层路由：`qwen3.5-flash` 主判定
- 指标分支二级判断：`qwen3.5-flash` 主判定
- 程序规则：仅在模型分类失败、超时或返回无效结构时兜底

相关代码位置：

- LLM 路由兜底规则与解析：
  [src/finance_agent_service/runtime/intent.py](D:/work/projects/RAG/src/finance_agent_service/runtime/intent.py)
- 路由接入主流程：
  [src/finance_agent_service/runtime/agent_service.py](D:/work/projects/RAG/src/finance_agent_service/runtime/agent_service.py)
- 分类 prompt：
  [src/finance_agent_service/runtime/prompts.py](D:/work/projects/RAG/src/finance_agent_service/runtime/prompts.py)
