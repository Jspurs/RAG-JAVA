# RAG-Java GitHub Actions + K8s 发布指南

本文说明如何把当前仓库接到 GitHub Actions，并在代码 push 到 `main` 后自动构建镜像、推送镜像、再更新 Kubernetes。

## 1. 这份方案做了什么

当前仓库里的工作流文件是：

- [`.github/workflows/ci-cd.yml`](../.github/workflows/ci-cd.yml)

它分两段：

1. `build-test-package`
2. `deploy-k8s`

整体链路是：

1. 拉代码
2. 用 `./mvnw -B clean package` 构建
3. `docker build` 构建镜像
4. 推送到 GHCR
5. 连接你的 Kubernetes 集群
6. 创建/更新 `finance-agent-secrets`
7. `kubectl apply` 发布清单
8. `kubectl set image` 更新 Java 服务镜像
9. 等待 rollout 完成

## 2. 发布前你要准备什么

### 2.1 GitHub 仓库

先把本地项目推到 GitHub 仓库，例如：

```powershell
git remote -v
git push -u origin main
```

### 2.2 一个可访问的 Kubernetes 集群

这个集群需要允许 GitHub Actions 所在机器访问。

注意：

- 如果你现在跑的是本机 Docker Desktop / kind，本地集群默认并不能直接给 GitHub Actions 用
- GitHub Actions 是远程机器，不会访问你电脑上的 `127.0.0.1`

所以要走这套自动发布，你通常需要：

- 云上 K8s
- 公司内网可打通的 K8s Runner
- 或自建 self-hosted runner

如果你当前只有本机 K8s，那么更适合先用手动发布文档。

## 3. 仓库里已经准备好的内容

当前仓库已经有这些基础能力：

- `Dockerfile`
- `.github/workflows/ci-cd.yml`
- `k8s/namespace.yaml`
- `k8s/qdrant-pvc.yaml`
- `k8s/qdrant.yaml`
- `k8s/finance-agent-configmap.yaml`
- `k8s/finance-agent.yaml`
- `k8s/finance-agent-secret.example.yaml`

另外，`finance-agent.yaml` 里的等待容器仍然复用应用镜像，但 workflow 我已经改成同时更新这两个容器的镜像，所以 GitHub Actions 发布时不会再出现“主容器切到了 GHCR，新 `initContainer` 还停留在本地镜像名”的问题。

## 4. 你需要在 GitHub 上配置哪些 Secret

打开你的仓库页面：

`Settings -> Secrets and variables -> Actions`

至少配置两个：

### 4.1 `LLM_API_KEY`

作用：

- 工作流发布时自动创建或更新 K8s Secret
- Java 服务启动后从环境变量读取这个值

### 4.2 `KUBE_CONFIG`

作用：

- 让 GitHub Actions 能连接你的 Kubernetes 集群

它的值通常来自本地：

```powershell
kubectl config view --raw
```

把输出完整复制到 GitHub Secret `KUBE_CONFIG` 中。

前提是这个 kubeconfig 指向的是 GitHub Actions 真能连通的集群。

## 5. 当前工作流具体怎么执行

### 5.1 触发条件

当前配置是：

- push 到 `main`
- 手工点击 `Run workflow`

### 5.2 构建阶段

工作流执行：

```bash
./mvnw -B clean package
```

作用：

- 编译
- 测试
- 打包

然后执行：

```bash
docker build -t $IMAGE_NAME:${GITHUB_SHA} .
```

作用：

- 生成当前提交对应的唯一镜像

### 5.3 推送镜像阶段

镜像会推到：

```text
ghcr.io/<github用户名或组织>/finance-agent-service
```

并推送两个 tag：

- `${github.sha}`
- `latest`

### 5.4 发布到 K8s

工作流里会执行：

```bash
kubectl create namespace finance-agent --dry-run=client -o yaml | kubectl apply -f -
kubectl create secret generic finance-agent-secrets \
  -n finance-agent \
  --from-literal=LLM_API_KEY='${{ secrets.LLM_API_KEY }}' \
  --dry-run=client -o yaml | kubectl apply -f -
```

作用：

- 命名空间不存在就创建
- 自动写入最新的 `LLM_API_KEY`

然后会执行：

```bash
kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/qdrant-pvc.yaml
kubectl apply -f k8s/qdrant.yaml
kubectl apply -f k8s/finance-agent-configmap.yaml
kubectl apply -f k8s/finance-agent.yaml
kubectl set image deployment/finance-agent-service \
  wait-for-qdrant=$IMAGE_NAME:${{ github.sha }} \
  finance-agent-service=$IMAGE_NAME:${{ github.sha }} \
  -n finance-agent
```

作用：

- 保证清单存在
- 把 Java 服务切到本次新镜像

## 6. 自动发布时会不会把 Qdrant 数据覆盖掉

正常不会。

原因：

- Qdrant 数据存在 PVC 里
- `kubectl apply` 更新 Deployment 不会删除 PVC
- Java 服务更新镜像也不会清空 Qdrant

只要你没有主动删除：

- `qdrant-data` PVC
- 整个命名空间
- 整个集群

已有向量数据就会保留。

## 7. 当前这套方案里 Qdrant 也会被发布吗

会。

因为 workflow 里执行了：

```bash
kubectl apply -f k8s/qdrant.yaml
```

但这不等于每次都重建空库。它只是对现有 Deployment 做声明式同步。

## 8. 如果以后我要改 Key，怎么走发布

这套方案里不需要改仓库文件。

你只需要：

1. 去 GitHub 仓库修改 `LLM_API_KEY` Secret
2. 重新触发一次 workflow

工作流就会：

- 重建/更新 K8s Secret
- 滚动更新应用

这是比手工改本地 `finance-agent-secret.yaml` 更适合长期维护的方式。

## 9. 正常发布命令是什么

本地改完代码后：

```powershell
git add .
git commit -m "your change"
git push origin main
```

作用：

- `push` 到 `main` 后自动触发 workflow

如果你只想手动点一次：

1. 打开 GitHub 仓库
2. 进入 `Actions`
3. 选择 `ci-cd`
4. 点击 `Run workflow`

## 10. 如何检查 workflow 是否成功

在 GitHub Actions 页面看每次运行记录，或者本地用 GitHub API 查：

```powershell
curl.exe -s https://api.github.com/repos/Jspurs/RAG-JAVA/actions/runs
```

你重点看：

- `status`
- `conclusion`

## 11. 目前这套 GitHub 发布我实际核对到了什么

这次整理文档时，我实际核对了：

- 工作流文件内容和仓库当前 K8s 清单一致
- 远程镜像更新命令存在
- Secret 注入命令存在
- 构建阶段已注入 `LLM_API_KEY`，避免真实集成测试在 CI 中因缺少 Key 直接失败
- `finance-agent.yaml` 当前仍使用本地镜像名作为默认值，但 workflow 已同时更新主容器和等待容器镜像

另外，我还查到当前公开仓库里已有一次 `ci-cd` 运行记录，但公开 API 显示它的结论是 `failure`。这说明：

- GitHub Actions 已经被触发过
- 但远程端到端发布还不能直接宣称“已经完全成功”

所以你应该这样理解这份文档：

- 流程设计和仓库配置我已经按当前代码核对并修正过
- 真正的远程 GitHub 自动发布成功，还需要你把 `KUBE_CONFIG` 和 `LLM_API_KEY` 配好后再触发一次验证

## 12. 推荐的落地方式

如果你当前目标是稳定上线，建议顺序是：

1. 先按手动 K8s 文档确认集群发布稳定
2. 再把同一套清单接到 GitHub Actions
3. 第一次 Actions 发布时重点看 Secret、镜像拉取权限、集群网络连通性

这是最稳的做法，因为问题会被切分得更清楚。
