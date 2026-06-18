# RAG-Java

Java finance RAG service based on Spring Boot, Qdrant, and MCP Streamable HTTP.

## Prerequisites

- JDK 17
- Docker Desktop
- `kubectl`
- Optional: a local kind cluster
- A valid `LLM_API_KEY`

## Repository Safety

This repository does not store a real API key in source control.

Before running locally, create your own local configuration from one of these templates:

- Copy `.env.example` to `.env` for Docker Compose
- Copy `scripts/local-env.example.ps1` to `scripts/local-env.ps1` for local PowerShell runs

These local files are ignored by Git.

## Local PowerShell Startup

1. Create your private local environment file:

```powershell
Copy-Item scripts\local-env.example.ps1 scripts\local-env.ps1
```

2. Edit `scripts/local-env.ps1` and replace:

```powershell
$env:LLM_API_KEY='replace-me'
```

3. Load the environment and start the app:

```powershell
. .\scripts\local-env.ps1
.\mvnw.cmd clean package
.\mvnw.cmd spring-boot:run
```

What this does:

- Loads your private environment variables into the current terminal
- Builds the project
- Starts the Spring Boot service with your real key from the shell environment

## Local Docker Compose

1. Create a private `.env` file:

```powershell
Copy-Item .env.example .env
```

2. Edit `.env` and replace:

```text
LLM_API_KEY=replace-me
```

3. Build and run:

```powershell
.\mvnw.cmd clean package
docker build -t finance-agent-service:local .
docker compose up -d
```

4. Verify:

```powershell
curl http://127.0.0.1:18000/healthz
docker logs -f rag-java-finance-agent
```

## Local Kubernetes

Create your private secret file first:

```powershell
notepad .\k8s\finance-agent-secret.yaml
```

Update:

```yaml
stringData:
  LLM_API_KEY: "your-real-key"
```

Apply manifests:

```powershell
kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/qdrant-pvc.yaml
kubectl apply -f k8s/qdrant.yaml
kubectl apply -f k8s/finance-agent-configmap.yaml
kubectl apply -f k8s/finance-agent-secret.yaml
kubectl apply -f k8s/finance-agent.yaml
```

Verify rollout:

```powershell
kubectl rollout status deployment/qdrant -n finance-agent --timeout=180s
kubectl rollout status deployment/finance-agent-service -n finance-agent --timeout=180s
kubectl get pods -n finance-agent
```

## GitHub Actions / GitHub Upload

Before pushing to GitHub:

- Keep `.env`, `scripts/local-env.ps1`, `.codex/`, and `target/` out of source control
- Never commit a real `LLM_API_KEY`

Required GitHub repository secrets:

- `LLM_API_KEY`
- `KUBE_CONFIG`

The workflow will:

1. Run `./mvnw -B clean package`
2. Build the Docker image
3. Push the image to GHCR
4. Update Kubernetes deployments with `kubectl`

## Common Commands

Build and test:

```powershell
.\mvnw.cmd clean package
```

Run real integration tests:

```powershell
.\mvnw.cmd "-Dtest=FinanceAgentServiceIntegrationTest#policyQaReturnsAnswerFromRealService" test
```

Stop Docker Compose:

```powershell
docker compose down
```
