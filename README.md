# helpdesk-java

Sistema de chamados de TI de uma empresa fictícia, feito como **projeto de demonstração**: API em Spring Boot, front em Angular, worker em .NET consumindo eventos do RabbitMQ e métricas no Prometheus/Grafana. Sobe inteiro com `docker compose up` ou num cluster Kubernetes local (kind).

![Lista de chamados](docs/front.png)

![Dashboard no Grafana](docs/grafana.png)

## Problema

Um time de suporte precisa registrar chamados, priorizar por SLA e avisar as pessoas quando algo muda, sem que a API fique lenta ou perca avisos quando o serviço de notificação cai. E o time de operação precisa enxergar a fila e os chamados abertos sem abrir o banco.

## Solução

- **API (Java 21, Spring Boot 4.2):** chamados, comentários e login com JWT. A prioridade define o SLA (baixa 72 h, média 24 h, alta 8 h, crítica 4 h). O status segue `ABERTO → EM_ATENDIMENTO → RESOLVIDO → FECHADO`; transição inválida devolve 409. Solicitante vê só os próprios chamados; técnico vê todos e muda o status.
- **Eventos:** a cada `chamado.criado` e `chamado.status_alterado` a API publica no RabbitMQ (exchange topic `helpdesk`).
- **Worker (.NET 10):** consome a fila `notificacoes`, grava a notificação no Postgres (schema próprio `notificador`) e simula o envio de e-mail.
- **Front (Angular 22):** login, lista com filtro por status, abertura de chamado, detalhe com comentários e troca de status.
- **Observabilidade:** a API expõe `/actuator/prometheus` (chamados por status, latência HTTP) e o worker expõe `/metrics` (eventos tratados, tempo do evento até a notificação). O Grafana já sobe com o dashboard provisionado.

## Arquitetura

```mermaid
flowchart LR
    U[Navegador] --> W[web<br/>nginx + Angular]
    W -- "/api/*" --> A[api<br/>Spring Boot]
    A --> PG[(Postgres)]
    A -- "publica após o commit" --> X{{exchange helpdesk}}
    X --> Q[fila notificacoes]
    Q --> N[worker<br/>.NET]
    N -- "falha" --> E[notificacoes.espera<br/>TTL 5 s]
    E -- "volta" --> Q
    N -- "3 falhas ou mensagem inválida" --> D[notificacoes.dlq]
    N --> PG
    P[Prometheus] -. coleta .-> A
    P -. coleta .-> N
    G[Grafana] --> P
```

## Decisões e trade-offs

- **Evento só depois do commit.** O serviço dispara um evento de aplicação e o publicador usa `@TransactionalEventListener(AFTER_COMMIT)`. Assim o worker nunca recebe um chamado que sofreu rollback. O custo: se a API cair entre o commit e a publicação, o evento se perde. O passo seguinte seria uma tabela outbox.
- **Publisher confirms.** A API espera a confirmação do RabbitMQ, então uma falha de publicação aparece no log e na métrica em vez de sumir.
- **Worker idempotente.** Cada evento leva um `idEvento`; a notificação é gravada com `ON CONFLICT (id_evento) DO NOTHING`. Entrega repetida (o RabbitMQ garante "pelo menos uma vez") vira no-op.
- **Retry com fila de espera e DLQ.** Ack manual. Erro temporário manda a mensagem para `notificacoes.espera` (TTL 5 s, que devolve para a fila principal); depois de 3 tentativas, ou se a mensagem for inválida, ela vai para `notificacoes.dlq`. Nada é descartado em silêncio e o worker não fica num loop quente.
- **Uma origem só.** O nginx do front repassa `/api/*` para a API, então a API não precisa de CORS, nem no compose nem no Kubernetes.
- **Métricas só na rede interna.** O nginx devolve 404 para `/api/actuator/*`. No Kubernetes a API é um Service ClusterIP e só o front tem NodePort. No compose a porta 8080 da API fica aberta para facilitar o desenvolvimento.
- **Imagens sem root.** Build multi-stage; a API roda como UID 65534, o worker como o usuário `app` da imagem do .NET e o front em `nginx-unprivileged`. Os manifestos exigem `runAsNonRoot`.
- **JWT simples.** HS256 com `JWT_SEGREDO`; sem a variável a API gera uma chave aleatória a cada subida (por isso 1 réplica da API no kind).

## Como rodar

Pré-requisito: Docker. Usuários de demonstração (criados pela migration): `ana` e `carla` (solicitantes) e `bruno` (técnico), senha `senha123`.

### Docker Compose

```bash
docker compose up --build
```

| Serviço | Endereço |
|---|---|
| Front | http://localhost:4200 |
| API (Swagger) | http://localhost:8080/swagger-ui |
| RabbitMQ (guest/guest) | http://localhost:15672 |
| Prometheus | http://localhost:9090 |
| Grafana | http://localhost:3000 |

Porta ocupada? `PG_PORTA`, `API_PORTA` e `GRAFANA_PORTA` mudam as portas do host, por exemplo `PG_PORTA=15432 API_PORTA=18080 GRAFANA_PORTA=13000 docker compose up --build`.

### Kubernetes (kind)

Precisa de [kind](https://kind.sigs.k8s.io/) e kubectl. No Windows:

```powershell
powershell -ExecutionPolicy Bypass -File infra\k8s\subir.ps1
```

O script cria o cluster `helpdesk`, constrói as três imagens, carrega no kind e aplica `infra/k8s/` (Deployments, Services, ConfigMap, Secret de exemplo, probes do Actuator e requests/limits). O front fica em http://localhost:30080. Para remover: `kind delete cluster --name helpdesk`.

O Secret do repositório tem só as senhas de demonstração do compose; num ambiente real ele viria de um cofre.

## Testes

```bash
cd api && ./mvnw -q test                  # JUnit 5 + Mockito + Testcontainers (Postgres e RabbitMQ)
cd web && npm test -- --watch=false       # Vitest
cd worker && dotnet test Notificador.slnx # xUnit
```

O CI (GitHub Actions) roda os três em jobs paralelos e constrói as três imagens Docker, conferindo que nenhuma roda como root.

## O que eu faria a seguir

- Outbox na API para não perder evento entre o commit e a publicação.
- Prometheus e Grafana também no cluster, e um Ingress no lugar do NodePort.
- Segredo do JWT e senhas vindos de um cofre, com mais de uma réplica da API.
- Notificação real por e-mail e um painel para reprocessar a DLQ.
