# Design Document - Customer Support AI Agent

## 1. Objective and Scope

This document explains the architecture, runtime behavior, and operational design of the Customer Support AI Agent.

Business objective:

- Resolve high-volume support intents (order status and refunds) through a conversational channel
- Preserve policy compliance by enforcing business rules in backend services
- Provide a reusable technical pattern for future support automations

In-scope capabilities:

- Order lookup by ID
- Order lookup by customer name
- Refund processing with rule validation

## 2. Stakeholders and Outcomes

Primary stakeholders:

- Customer support operations
- Product owner / business analyst
- Engineering and platform teams

Target outcomes:

- Lower manual handling time for simple requests
- Consistent refund policy execution
- Improved support response speed

## 3. Current Implementation Snapshot

Codebase-aligned runtime components:

- **Package root**: `com.ai.customer.support.agent`
- **Application class**: `CustomerSupportAIAgentApplication`
- **API endpoint**: `POST /api/chat` in `ChatController`
- **Agent orchestration**: `SupportAgent`
- **LLM client wiring**: `AgentConfig` (system prompt + tool registration)
- **Tool surface**: `OrderTools` (`@Tool` annotated methods)
- **Business rules**: `OrderService` (includes `RefundResult` record)
- **Persistence**: PostgreSQL + Spring Data JPA (`OrderRepository`)
- **Domain model**: `Order` entity, `OrderDto` record, `OrderStatus` enum
- **DB lifecycle**: Flyway migrations (`V1__create_orders_table.sql`, `V2__seed_orders.sql`)
- **Default model**: `qwen2.5:3b` via `application.yml`

## 4. High-Level Architecture

```mermaid
graph TB
    User["User or Client"]
    Controller["ChatController - POST /api/chat"]
    Agent["SupportAgent"]
    ChatClient["Spring AI ChatClient"]
    LLM["Ollama LLM - qwen2.5 3b"]
    Tools["OrderTools - Tool methods"]
    Service["OrderService"]
    Repo["OrderRepository"]
    DB[("PostgreSQL - orders table")]

    User -->|"HTTP POST text/plain"| Controller
    Controller --> Agent
    Agent --> ChatClient
    ChatClient <-->|"prompt + tool calls"| LLM
    ChatClient -->|"invokes"| Tools
    Tools --> Service
    Service --> Repo
    Repo --> DB
```

## 5. Functional Flow

### 5.1 Order status flow

```mermaid
sequenceDiagram
    participant User
    participant Controller as ChatController
    participant Agent as SupportAgent
    participant Client as ChatClient
    participant LLM as Ollama (qwen2.5:3b)
    participant Tools as OrderTools
    participant Service as OrderService
    participant Repo as OrderRepository
    participant DB as PostgreSQL

    User->>Controller: POST /api/chat "What is the status of order X?"
    Controller->>Agent: chat(message)
    Agent->>Client: prompt().user(message).call()
    Client->>LLM: message + tool schemas
    LLM-->>Client: tool_call getOrderDetails("X")
    Client->>Tools: getOrderDetails("X")
    Tools->>Service: findById("X")
    Service->>Repo: findById(UUID)
    Repo->>DB: SELECT by UUID
    DB-->>Repo: order row
    Repo-->>Service: Optional<Order>
    Service-->>Tools: Optional<Order>
    Tools-->>Client: OrderDto (or null)
    Client->>LLM: tool result
    LLM-->>Client: natural-language response
    Client-->>Agent: content()
    Agent-->>Controller: text
    Controller-->>User: 200 response
```

### 5.2 Customer orders lookup flow

```mermaid
sequenceDiagram
    participant User
    participant LLM as Ollama (qwen2.5:3b)
    participant Tools as OrderTools
    participant Service as OrderService
    participant Repo as OrderRepository

    User->>LLM: "Show me all orders for Alice Johnson"
    LLM->>Tools: getOrdersByCustomer("Alice Johnson")
    Tools->>Service: findByCustomerName("Alice Johnson")
    Service->>Repo: findByCustomerNameIgnoreCase("Alice Johnson")
    Repo-->>Service: List<Order>
    Service-->>Tools: List<Order>
    Tools-->>LLM: List<OrderDto>
    LLM-->>User: formatted order list
```

### 5.3 Refund flow

```mermaid
sequenceDiagram
    participant User
    participant LLM as Ollama (qwen2.5:3b)
    participant Tools as OrderTools
    participant Service as OrderService
    participant Repo as OrderRepository

    User->>LLM: "Refund order X"
    LLM->>Tools: getOrderDetails("X")
    Tools->>Service: findById("X")
    Service-->>Tools: Optional<Order>
    Tools-->>LLM: OrderDto

    alt eligible (DELIVERED and refunded=false)
        LLM->>Tools: processRefund("X")
        Tools->>Service: processRefund("X")
        Service->>Repo: findById(UUID)
        Service->>Repo: save(order with refunded=true)
        Service-->>Tools: RefundResult(success=true, message)
        Tools-->>LLM: success message
    else ineligible (not DELIVERED or already refunded)
        LLM->>Tools: processRefund("X")
        Tools->>Service: processRefund("X")
        Service-->>Tools: RefundResult(success=false, reason)
        Tools-->>LLM: rejection reason
    end

    LLM-->>User: final business response
```

## 6. Domain Rules

Refund policy enforced in `OrderService.processRefund()`:

- Order must exist → else "Order not found: {id}"
- Order status must be `DELIVERED` → else "Only delivered orders can be refunded. Current status: {status}"
- Order must not already be refunded → else "Order has already been refunded."

If all conditions pass, `refunded` is set to `true` and the order is persisted within a `@Transactional` boundary.

## 7. Data Design

```mermaid
erDiagram
    ORDERS {
        UUID id PK
        VARCHAR(255) customer_name "NOT NULL"
        VARCHAR(20) status "PENDING | SHIPPED | DELIVERED"
        NUMERIC(10_2) amount "NOT NULL"
        BOOLEAN refunded "DEFAULT FALSE, NOT NULL"
        TIMESTAMP created_at "DEFAULT NOW(), NOT NULL"
    }
```

## 8. Migration and Environment Lifecycle

Migration behavior:

- Flyway runs on application startup (`spring.flyway.enabled: true`)
- Migration scripts are loaded from `classpath:db/migration`
- Versioned scripts execute once per database state

Operational implication with Docker:

- `docker-compose.yml` uses named volume `ai-agent-postgres-data_v1`
- Existing volume keeps `flyway_schema_history`, so old migrations do not rerun on restart
- To rerun from scratch, delete volume (`docker compose down -v`)

## 9. Component Responsibilities

| Component | Responsibility |
|-----------|---------------|
| `CustomerSupportAIAgentApplication` | Spring Boot entry point |
| `ChatController` | API contract (`POST /api/chat`), exception mapping (503/500) |
| `SupportAgent` | Orchestration boundary around `ChatClient`, response timing logs |
| `AgentConfig` | System prompt definition + `OrderTools` registration via `.defaultTools()` |
| `OrderTools` | LLM-callable `@Tool` methods: `getOrderDetails`, `getOrdersByCustomer`, `processRefund` |
| `OrderService` | Transaction management + refund policy enforcement |
| `OrderRepository` | JPA persistence abstraction (`findByCustomerNameIgnoreCase`) |
| `Order` | JPA entity mapping to `orders` table |
| `OrderDto` | Immutable record exposed to LLM tool responses |
| `OrderStatus` | Enum: `PENDING`, `SHIPPED`, `DELIVERED` |

## 10. Security and Compliance Controls

- LLM has no direct SQL access; only approved `@Tool` methods are callable
- Business policies executed server-side in Java (`OrderService`)
- Parameterized data access via Spring Data JPA repository methods
- Typed method signatures and UUID parsing reduce injection risk
- Secrets managed via `.env` file and environment variable substitution

## 11. Non-Functional Considerations

- **Observability**: Structured `[CONTROLLER]`, `[AGENT]`, `[TOOL]`, `[SERVICE]` log prefixes at INFO/DEBUG/WARN levels
- **Reliability**: Docker health checks for PostgreSQL (`pg_isready`) and Ollama (`/api/version`)
- **Connection pooling**: HikariCP with `maximum-pool-size: 20`
- **Portability**: Local-first stack for development and demos
- **Extensibility**: Add new tools without changing the API contract
- **GPU support**: Docker Compose reserves NVIDIA GPU for Ollama container

## 12. Extension Pattern

To add a new business capability:

1. Add a new `@Tool` method in `OrderTools` or create a new `*Tools` class annotated with `@Component`
2. Add/adjust service-layer rule handling in a corresponding `*Service` class
3. Register tool bean in `AgentConfig` via `.defaultTools(...)` if using a new tools class
4. Add a new Flyway migration if schema/data changes are needed
5. Update `README.md` and this design document with use cases and constraints

## 13. Suggested KPIs for Business Tracking

- Containment rate (requests solved without human transfer)
- Median response time per request
- Refund approval/rejection ratio by policy reason
- Repeat contact rate for the same order query
- Tool-call success rate and error rate
