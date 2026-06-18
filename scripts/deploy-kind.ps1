param(
    [string]$ClusterContext = "kind-rag-java",
    [string]$Namespace = "finance-agent",
    [string]$SecretFile = "k8s/finance-agent-secret.yaml"
)

$ErrorActionPreference = "Stop"

kubectl config use-context $ClusterContext | Out-Null

kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/qdrant-pvc.yaml
kubectl apply -f k8s/qdrant.yaml
kubectl apply -f k8s/finance-agent-configmap.yaml

if (Test-Path $SecretFile) {
    kubectl apply -f $SecretFile
} elseif ($env:LLM_API_KEY) {
    kubectl create secret generic finance-agent-secrets `
        --namespace $Namespace `
        --from-literal=LLM_API_KEY=$env:LLM_API_KEY `
        --dry-run=client -o yaml | kubectl apply -f -
}

kubectl apply -f k8s/finance-agent.yaml

kubectl rollout status deployment/qdrant -n $Namespace --timeout=180s
kubectl rollout status deployment/finance-agent-service -n $Namespace --timeout=180s
