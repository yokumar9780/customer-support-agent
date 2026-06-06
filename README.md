# Customer Support AI Agent

An AI-powered support assistant for e-commerce operations. The service accepts natural-language questions, uses tool calling to fetch order data or process refunds, and responds with business-safe answers backed by server-side rules.

## Business Purpose

- Reduce manual support effort for common order requests
- Improve first-response speed for order status and refund questions
- Keep policy enforcement deterministic (business rules stay in Java service layer)
- Provide an extensible foundation for future support workflows

## What This Project Does

- Exposes one API endpoint: `POST /api/chat`
- Uses Spring AI `ChatClient` with registered tools in `OrderTools`
- Uses `OrderService` to enforce refund eligibility (`DELIVERED` and not already refunded)
- Persists order data in PostgreSQL
- Applies schema and seed data via Flyway migrations (`V1`, `V2`)

## Tech Stack

- Java 25
- Spring Boot 4.0.6
- Spring AI 2.0.0-M8
- PostgreSQL 17 (Docker image)
- Flyway
- Ollama (`qwen2.5:3b` by default)

## Architecture At A Glance

1. Client sends plain text to `POST /api/chat`
2. `ChatController` forwards message to `SupportAgent`
3. `SupportAgent` calls Spring AI `ChatClient`
4. LLM decides whether to call tools from `OrderTools`
5. `OrderTools` delegates to `OrderService` and repository
6. Response is returned as plain text to the client

## Prerequisites

- Docker + Docker Compose
- Java 21+
- Internet access to pull Docker images and model on first run

## Environment and Configuration

Application settings are in `src/main/resources/application.yml`.

Default runtime values:

- DB host: `localhost`
- DB port: `5433`
- DB name: `agent_db`
- DB user: `dev_user`
- DB password: `dev_pass`
- Ollama host: `localhost`
- Ollama port: `11434`
- Ollama model: `qwen2.5:3b`

`docker-compose.yml` also supports environment overrides for PostgreSQL values.

## Quick Setup (Recommended)

### 1) Start PostgreSQL and Ollama

```sh
cd C:/development/yokumar9780-github/kiro-examples/ai-agent
docker compose up -d
```

### 2) Pull the default Ollama model inside the container

```sh
docker exec agent-ollama ollama pull qwen2.5:3b
```

### 3) Run the Spring Boot app

```sh
cd C:/development/yokumar9780-github/kiro-examples/ai-agent
./mvnw.cmd -q spring-boot:run
```

## Verify Database Migration Status

Flyway migrations in `src/main/resources/db/migration` run automatically on app startup.

```sh
docker exec -it agent-postgres psql -U dev_user -d agent_db -c "SELECT installed_rank, version, description, success FROM flyway_schema_history ORDER BY installed_rank;"
```

Expected versions:

- `1` -> `create orders table`
- `2` -> `seed orders`

Important behavior:

- Flyway runs each versioned migration once per database
- Because Docker uses a named volume (`ai-agent-postgres-data_v1`), data persists across restarts
- To re-run from scratch, reset the volume (see Troubleshooting)

## API Usage

### Endpoint

- Method: `POST`
- URL: `http://localhost:8080/api/chat`
- Content-Type: `text/plain`
- Body: natural-language message

### Example Requests

```sh
curl -X POST http://localhost:8080/api/chat -H "Content-Type: text/plain" -d "What is the status of order a1b2c3d4-e5f6-7890-abcd-ef1234567890?"
curl -X POST http://localhost:8080/api/chat -H "Content-Type: text/plain" -d "Show me all orders for Alice Johnson"
curl -X POST http://localhost:8080/api/chat -H "Content-Type: text/plain" -d "Can I get a refund for order a1b2c3d4-e5f6-7890-abcd-ef1234567890?"
```

### Error Handling

- `503` when Ollama is unreachable
- `500` for other unexpected server errors

## Sample Seed Data

Loaded by `V2__seed_orders.sql`:

- `a1b2c3d4-e5f6-7890-abcd-ef1234567890` (Alice Johnson, DELIVERED)
- `b2c3d4e5-f6a7-8901-bcde-f12345678901` (Bob Smith, SHIPPED)
- `c3d4e5f6-a7b8-9012-cdef-123456789012` (Alice Johnson, PENDING)
- `d4e5f6a7-b8c9-0123-defa-234567890123` (Carol White, DELIVERED)

## Troubleshooting

### Migrations did not run again

If the DB volume already contains `flyway_schema_history`, Flyway will not rerun `V1`/`V2`.

```sh
cd C:/development/yokumar9780-github/kiro-examples/ai-agent
docker compose down -v
docker compose up -d
./mvnw.cmd -q spring-boot:run
```

### Ollama connection refused

```sh
docker ps
docker logs agent-ollama
```

Then confirm the API is reachable at `http://localhost:11434/api/version`.

### Model not found

```sh
docker exec agent-ollama ollama list
docker exec agent-ollama ollama pull qwen2.5:3b
```

## Repository Structure

```text
src/main/java/com/example/aiagent/
|- AiAgentApplication.java
|- config/AgentConfig.java
|- controller/ChatController.java
|- model/Order.java
|- model/OrderDto.java
|- model/OrderStatus.java
|- repository/OrderRepository.java
|- service/OrderService.java
|- service/SupportAgent.java
`- tools/OrderTools.java
```

## Security and Operational Notes

- Keep business rules in `OrderService`; do not rely on prompt text for policy enforcement
- Do not commit real proxy credentials or secrets into `docker-compose.yml`
- Prefer environment variables or a local `.env` file for sensitive values

## License

MIT
