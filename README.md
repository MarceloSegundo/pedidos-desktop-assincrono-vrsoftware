# Pedidos Assíncronos

Aplicação desktop em Java Swing que envia pedidos a um serviço Spring Boot. O serviço processa os pedidos de forma assíncrona com RabbitMQ, e o desktop acompanha o status de cada um.

```
Swing ── POST /api/pedidos ──> Spring Boot ──> fila de entrada ──> consumidor
  │                                                                    │
  └── GET /api/pedidos/status/{id} (a cada 3 s) ──> status em memória <┘
```

## Como executar

Pré-requisitos: JDK 8 ou superior, Maven e Docker. As portas 8080, 5672 e 15672 precisam estar livres.

1. Subir o RabbitMQ e esperar que fique pronto:

   ```
   docker compose up -d --wait
   ```

2. Compilar e rodar os testes, que não dependem do RabbitMQ:

   ```
   mvn clean verify
   ```

3. Iniciar o backend:

   ```
   mvn -pl backend spring-boot:run
   ```

4. Em outro terminal, iniciar o desktop:

   ```
   mvn -pl desktop spring-boot:run
   ```

O painel do RabbitMQ fica em http://localhost:15672, com usuário e senha `pedidos`. Para encerrar e apagar os dados das filas: `docker compose down -v`.

## Estrutura

| Módulo | Conteúdo |
|---|---|
| `backend` | API REST, publicação, consumo e processamento dos pedidos |
| `desktop` | Janela Swing, cliente HTTP e polling de status |

Os módulos não compartilham classes. O contrato entre eles é o JSON da API.

## API

### `POST /api/pedidos`

```bash
curl -i -X POST http://localhost:8080/api/pedidos \
  -H "Content-Type: application/json" \
  -d '{"id":"3f0c8f3e-5d0b-4a55-9a53-0f5b8a4f7c11","produto":"Teclado","quantidade":2,"dataCriacao":"2026-12-26T10:30:00"}'
```

| Resposta | Quando |
|---|---|
| 202 com o `id` | O RabbitMQ confirmou o recebimento |
| 400 | Dados inválidos |
| 409 | Já existe pedido com esse `id` |
| 503 | RabbitMQ indisponível |

### `GET /api/pedidos/status/{id}`

```bash
curl -i http://localhost:8080/api/pedidos/status/3f0c8f3e-5d0b-4a55-9a53-0f5b8a4f7c11
```

No PowerShell, os dois exemplos equivalem a:

```powershell
$pedido = @{ id = "3f0c8f3e-5d0b-4a55-9a53-0f5b8a4f7c12"; produto = "Teclado"; quantidade = 2; dataCriacao = "2026-12-26T10:30:00" }
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/pedidos -ContentType "application/json" -Body ($pedido | ConvertTo-Json)
Invoke-RestMethod http://localhost:8080/api/pedidos/status/3f0c8f3e-5d0b-4a55-9a53-0f5b8a4f7c12
```

Retorna `RECEBIDO`, `PROCESSANDO`, `SUCESSO` ou `FALHA`. Se o `id` for desconhecido, a resposta é 404.

Os erros desses endpoints seguem o formato `{"status": 400, "mensagem": "quantidade deve ser maior que zero"}`.

## Filas e DLQ

| Fila | Conteúdo |
|---|---|
| `pedidos.entrada.marcelo-segundo` | Pedidos aguardando processamento |
| `pedidos.entrada.marcelo-segundo.dlq` | Pedidos cujo processamento falhou |
| `pedidos.status.sucesso.marcelo-segundo` | Avisos de sucesso |
| `pedidos.status.falha.marcelo-segundo` | Avisos de falha, com o motivo |

O processamento simulado leva de 1 a 3 segundos e falha em 20% dos casos. Quando falha:

1. o consumidor publica um aviso na fila de falha;
2. rejeita a mensagem original, sem devolvê-la à fila;
3. o RabbitMQ a move para a DLQ, porque a fila de entrada foi criada com `x-dead-letter-exchange` e `x-dead-letter-routing-key`.

As filas de status e a DLQ não têm consumidor, então as mensagens podem ser vistas no painel.

## Configuração

| Variável | Padrão |
|---|---|
| `RABBITMQ_HOST` | `localhost` |
| `RABBITMQ_PORT` | `5672` |
| `RABBITMQ_USERNAME` | `pedidos` |
| `RABBITMQ_PASSWORD` | `pedidos` |
| `RABBITMQ_VHOST` | `/` |
| `RABBITMQ_SSL` | `false` |
| `BACKEND_URL` (desktop) | `http://localhost:8080` |

Para usar um servidor CloudAMQP, defina as variáveis antes de iniciar o backend. Em planos compartilhados, o vhost costuma ser o próprio nome do usuário.

```bash
export RABBITMQ_HOST=<servidor>.cloudamqp.com
export RABBITMQ_PORT=5671
export RABBITMQ_SSL=true
export RABBITMQ_USERNAME=<usuario>
export RABBITMQ_PASSWORD=<senha>
export RABBITMQ_VHOST=<usuario>
```

No PowerShell, a forma é `$env:RABBITMQ_HOST = "<servidor>.cloudamqp.com"`.

## Decisões técnicas

- **Java 8 e Spring Boot 2.7.18:** o projeto prioriza a compatibilidade com Java 8, e essa é a última versão do Spring Boot que a oferece. Ela não recebe mais correções gratuitas; a evolução natural é migrar para Java 17+ e um Spring Boot atual.
- **Confirmação de publicação:** a API só responde 202 depois que o RabbitMQ confirma a mensagem. Sem isso, um pedido poderia se perder após ser aceito.
- **Status gravado antes da publicação:** o consumidor pode começar antes de o POST terminar. Gravar depois poderia sobrescrever um status mais novo.
- **Modelos sem anotações:** a validação fica no `PedidoRequest`, na camada web, e o `Pedido` é um POJO.
- **Interface responsiva:** um `Timer` dispara o polling, as requisições rodam em `SwingWorker`, e a tela só é atualizada na EDT. Um ciclo não começa antes de o anterior terminar.

## Limitações conhecidas

- O status fica em memória: perde-se quando o backend reinicia e cresce enquanto ele roda. Os pedidos que estavam na fila ainda são processados. Os já concluídos aparecem como `NÃO ENCONTRADO` no desktop, que segue consultando até ser fechado.
- Se a confirmação do RabbitMQ se perder, o cliente recebe erro, embora o pedido possa ser processado.
- Se o backend ou o RabbitMQ cair durante um processamento, o pedido é entregue de novo e pode ser processado duas vezes. Nesse caso, as filas de status podem ter mais de um aviso para o mesmo pedido.
- Se só a publicação do aviso de falha não funcionar, o pedido vai para a DLQ, mas seu status continua `PROCESSANDO`.
- Com 3 consumidores em paralelo, a ordem de conclusão não é garantida.
- Não há reprocessamento automático da DLQ.
