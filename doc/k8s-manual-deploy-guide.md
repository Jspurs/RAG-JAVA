# RAG-Java 手动 K8s 发布指南

本文是基于当前仓库和本地真实环境整理的手动发布步骤，适用于你自己在本机或一台能访问集群的机器上执行。

## 1. 这份指南适合什么场景

- 你本地已经有 Docker Desktop + Kubernetes
- 你希望自己控制每一步，不依赖 GitHub Actions
- 你想先确认应用在 K8s 中能稳定运行，再考虑自动化发布

## 2. 发布前确认

进入项目根目录：

```powershell
cd D:\work\projects\RAG-Java
```

确认集群上下文：

```powershell
kubectl config current-context
kubectl get nodes
```

作用：

- 第一条确认你当前连的是哪个集群
- 第二条确认集群本身可用

## 3. 准备本地私有 Secret

第一次使用时，复制示例文件：

```powershell
Copy-Item k8s\finance-agent-secret.example.yaml k8s\finance-agent-secret.yaml
notepad .\k8s\finance-agent-secret.yaml
```

把这里：

```yaml
stringData:
  LLM_API_KEY: "replace-me"
```

改成你的真实 Key。

作用：

- 这个文件不会进 Git
- K8s 发布时会把真实 `LLM_API_KEY` 注入到 Pod 里

## 4. 本地构建 Jar

```powershell
.\mvnw.cmd clean package
```

作用：

- 编译代码
- 执行测试
- 生成 `target/*.jar`

## 5. 构建 Docker 镜像

```powershell
docker build -t finance-agent-service:local .
```

作用：

- 把当前代码打成应用镜像
- 本地 K8s 会直接使用这个镜像

## 6. 如果你用的是 kind，把镜像导入集群

如果当前集群是 `kind-rag-java`，执行：

```powershell
kind load docker-image finance-agent-service:local --name rag-java
```

作用：

- kind 集群节点容器默认拿不到你宿主机本地镜像
- 这一步是把镜像灌进 kind 节点里

如果你不是 kind，而是 Docker Desktop 自带 Kubernetes，通常不需要这一步。

## 7. 应用 K8s 清单

按顺序执行：

```powershell
kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/qdrant-pvc.yaml
kubectl apply -f k8s/qdrant.yaml
kubectl apply -f k8s/finance-agent-configmap.yaml
kubectl apply -f k8s/finance-agent-secret.yaml
kubectl apply -f k8s/finance-agent.yaml
```

作用：

- `namespace.yaml`：创建命名空间
- `qdrant-pvc.yaml`：为 Qdrant 申请持久化存储
- `qdrant.yaml`：发布向量库
- `finance-agent-configmap.yaml`：注入非敏感配置
- `finance-agent-secret.yaml`：注入真实 API Key
- `finance-agent.yaml`：发布 Java 服务

## 8. 等待发布完成

```powershell
kubectl rollout status deployment/qdrant -n finance-agent --timeout=180s
kubectl rollout status deployment/finance-agent-service -n finance-agent --timeout=180s
kubectl get pods,svc,pvc -n finance-agent -o wide
```

作用：

- 等待新 Pod 真正可用
- 查看服务、PVC、Pod 是否都已就绪

## 9. 验证应用可用

开一个端口转发窗口：

```powershell
kubectl port-forward -n finance-agent svc/finance-agent-service 18000:8000
```

另开一个窗口执行：

```powershell
curl http://127.0.0.1:18000/healthz
```

预期：

```json
{"status":"ok"}
```

作用：

- 这是最直接的服务可用性验证

## 10. 验证 Qdrant 还保留了已有向量数据

端口转发：

```powershell
kubectl port-forward -n finance-agent svc/qdrant 16333:6333
```

查看集合：

```powershell
curl http://127.0.0.1:16333/collections
```

当前这套环境里，已经确认过至少存在：

- `policy_flow`
- `metrics`

作用：

- 确认不是只把服务发起来了，而是向量库也还在

## 11. 重新发布时会不会丢数据

正常执行：

```powershell
kubectl apply -f k8s/finance-agent.yaml
```

或重新构建后再次发布，只会更新 Java 服务 Pod，不会清掉 Qdrant 里的数据。

原因是：

- Qdrant 数据挂在 PVC 上
- Pod 重建不等于 PVC 删除

真正会丢数据的情况通常是：

- 你删除了 `qdrant-data` 这个 PVC
- 你删除了整个 kind 集群
- 你主动清空了 Qdrant 集合

## 12. 当前仓库里和存储相关的注意点

`k8s/qdrant-pvc.yaml` 现在默认配置是：

```yaml
requests:
  storage: 256Mi
```

但如果你的集群里此前已经创建过 `2Gi` 的 PVC，它不会因为改了 YAML 就自动缩成 `256Mi`。

也就是说：

- 新环境按 `256Mi` 创建
- 老环境继续保持原来的大小

## 13. 一条命令脚本

仓库里已经有一个辅助脚本：

```powershell
.\scripts\deploy-kind.ps1
```

它会自动执行：

- 应用 namespace
- 应用 PVC
- 应用 Qdrant
- 应用 ConfigMap
- 自动读取 `k8s/finance-agent-secret.yaml` 或当前 shell 的 `LLM_API_KEY`
- 应用 Java 服务
- 等待 rollout

如果你本地 context 不是默认的 `kind-rag-java`，可以传参：

```powershell
.\scripts\deploy-kind.ps1 -ClusterContext your-context-name
```

## 14. 故障排查命令

看 Pod：

```powershell
kubectl get pods -n finance-agent
```

看服务日志：

```powershell
kubectl logs -n finance-agent deployment/finance-agent-service -f
```

看 Qdrant 日志：

```powershell
kubectl logs -n finance-agent deployment/qdrant -f
```

看 Pod 事件：

```powershell
kubectl describe pod -n finance-agent <pod-name>
```

看 Secret 是否存在：

```powershell
kubectl get secret -n finance-agent
```

## 15. 我这次实际验证了什么

本次整理文档前，我又核对了当前集群状态，并在 `2026-06-21` 实际跑通过完整 `.\mvnw.cmd clean package`，确认过：

- `finance-agent-service` Pod 运行中
- `qdrant` Pod 运行中
- `qdrant-data` PVC 已绑定
- 现网集合仍能查到

所以这份手动发布指南是按当前真实仓库和真实集群结构写的，不是虚构流程。
