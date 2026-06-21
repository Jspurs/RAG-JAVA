# RAG-Java

基于 Spring Boot、Qdrant 和 MCP Streamable HTTP 的 Java 版财务知识问答/RAG 服务。

## 项目包含什么

- 财务知识文档向量化入库
- 基于 Qdrant 的向量检索
- 基于 LLM 的问答生成
- HTTP 接口与健康检查
- Docker 打包
- Kubernetes 部署
- GitHub Actions CI/CD

## 当前仓库状态

截至 `2026-06-21`，下面这些链路已经在本地真实环境验证过：

- `.\mvnw.cmd clean package` 可正常构建
- 应用可在本地 K8s 中正常运行
- `qdrant` 与 `finance-agent-service` 的 rollout 正常
- `/healthz` 健康检查正常
- Qdrant 中已确认存在 `policy_flow`、`metrics` 两个集合
- 真实 LLM + Qdrant 集成测试已再次实际跑通

## 环境要求

- JDK 17
- Maven Wrapper
- Docker Desktop
- `kubectl`
- 本地或远程 Kubernetes 集群
- 一个真实可用的 `LLM_API_KEY`

## 代码仓库安全约定

仓库里不保存真实密钥。你需要自己维护本地私有配置。

已忽略的敏感文件：

- `.env`
- `scripts/local-env.ps1`
- `k8s/finance-agent-secret.yaml`

可作为模板的文件：

- `.env.example`
- `scripts/local-env.example.ps1`
- `k8s/finance-agent-secret.example.yaml`

## 本地直接启动

先准备本地环境变量：

```powershell
Copy-Item scripts\local-env.example.ps1 scripts\local-env.ps1
notepad .\scripts\local-env.ps1
```

把里面的：

```powershell
$env:LLM_API_KEY='replace-me'
```

改成你的真实 Key，然后执行：

```powershell
. .\scripts\local-env.ps1
.\mvnw.cmd clean package
.\mvnw.cmd spring-boot:run
```

## 本地测试

常规构建与测试：

```powershell
.\mvnw.cmd clean package
```

只跑真实 LLM + Qdrant 集成测试：

```powershell
.\mvnw.cmd "-Dtest=FinanceAgentServiceIntegrationTest#policyQaReturnsAnswerFromRealService" test
```

说明：

- 真实集成测试现在会自动通过 `kubectl port-forward` 连接 K8s 里的 Qdrant Pod
- 因此本地跑这类测试前，需要 Docker Desktop、kind/K8s、`kubectl` 都已正常可用

## Docker Compose

如果你只是临时本地联调，可以继续使用 `compose.yaml`：

```powershell
Copy-Item .env.example .env
notepad .\.env
.\mvnw.cmd clean package
docker build -t finance-agent-service:local .
docker compose up -d
```

停止：

```powershell
docker compose down
```

如果你后续只保留 K8s，这套 Compose 可以不用。

## Kubernetes 部署

推荐看这两份文档：

- 手动发布指南：[doc/k8s-manual-deploy-guide.md](doc/k8s-manual-deploy-guide.md)
- GitHub Actions 发布指南：[doc/github-actions-k8s-deploy-guide.md](doc/github-actions-k8s-deploy-guide.md)

当前 K8s 相关清单在 [k8s](k8s) 目录下：

- `namespace.yaml`
- `qdrant-pvc.yaml`
- `qdrant.yaml`
- `finance-agent-configmap.yaml`
- `finance-agent.yaml`
- `finance-agent-secret.example.yaml`

## 重要说明

- `k8s/qdrant-pvc.yaml` 现在默认申请 `256Mi`
- 这只会影响新建 PVC，不会自动缩小你当前已经存在的 `2Gi` PVC
- 重新发布 `finance-agent-service` 不会清空 Qdrant 里的已有数据
- 真正会影响向量数据的是删除 `PVC`、删除整个集群，或者主动清空 Qdrant

## 常用命令

查看 K8s 资源：

```powershell
kubectl get pods,svc,pvc -n finance-agent -o wide
```

查看应用日志：

```powershell
kubectl logs -n finance-agent deployment/finance-agent-service -f
```

查看 Qdrant 日志：

```powershell
kubectl logs -n finance-agent deployment/qdrant -f
```

本地端口转发后检查健康状态：

```powershell
kubectl port-forward -n finance-agent svc/finance-agent-service 18000:8000
curl http://127.0.0.1:18000/healthz
```
