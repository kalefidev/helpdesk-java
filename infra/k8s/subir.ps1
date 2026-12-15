# Sobe o helpdesk num cluster kind local: cria o cluster, constrói e carrega as imagens e aplica os manifestos.
# Uso (na raiz do repo): powershell -ExecutionPolicy Bypass -File infra\k8s\subir.ps1
# Sem 'Stop': no PowerShell 5.1 o stderr do kind/docker viraria erro. Os passos checam $LASTEXITCODE.
$raiz = Resolve-Path "$PSScriptRoot\..\.."
$cluster = 'helpdesk'

$existia = [bool](kind get clusters | Select-String -Quiet "^$cluster$")
if (-not $existia) {
    kind create cluster --name $cluster --config "$raiz\infra\kind.yaml"
    if ($LASTEXITCODE) { throw 'kind create cluster falhou' }
}

foreach ($app in 'api', 'web', 'worker') {
    docker build -q -t "helpdesk-${app}:local" "$raiz\$app"
    if ($LASTEXITCODE) { throw "docker build $app falhou" }
    kind load docker-image "helpdesk-${app}:local" --name $cluster
    if ($LASTEXITCODE) { throw "kind load $app falhou" }
}

kubectl --context "kind-$cluster" apply -f "$raiz\infra\k8s"
if ($LASTEXITCODE) { throw 'kubectl apply falhou' }
# Cluster já existia: a imagem :local foi reconstruída com o mesmo nome, então reinicia para pegar a nova.
if ($existia) { kubectl --context "kind-$cluster" rollout restart deployment/api deployment/web deployment/worker }
kubectl --context "kind-$cluster" rollout status deployment/api deployment/web deployment/worker --timeout=5m
if ($LASTEXITCODE) { throw 'os pods não ficaram prontos' }

Write-Host 'Pronto: http://localhost:30080 (ana/bruno/carla, senha senha123). Remover: kind delete cluster --name helpdesk'
