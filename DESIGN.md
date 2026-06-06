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

- API endpoint: `POST /api/chat` in `ChatController`
- Agent orchestration: `SupportAgent`
- LLM client wiring: `AgentConfig`
- Tool surface: `OrderTools` (`@Tool` annotated methods)
- Business rules: `OrderService`
- Persistence: PostgreSQL + Spring Data JPA
- DB lifecycle: Flyway migrations (`V1__create_orders_table.sql`, `V2__seed_orders.sql`)
- Default model: `qwen2.5:3b` via `application.yml`

## 4. High-Level Architecture

```mermaid
graph TB
    User[User or Client]
    Controller[ChatController\nPOST /api/chat]
    Agent[SupportAgent]
    ChatClient[Spring AI ChatClient]
    LLM[Ollama LLM\nqwen2.5:3b]
    Tools[OrderTools\n@Tool methods]
    Service[OrderService]
    DB[(PostgreSQL\norders table)]

    User -->|HTTP POST| Controller
    Controller --> Agent
    Agent --> ChatClient
    ChatClient <-->|prompt + tool calls| LLM
    ChatClient -->|invokes| Tools
    Tools --> Service
    Service --> DB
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
    participant DB as PostgreSQL

    User->>Controller: POST /api/chat "What is the status of order X?"
    Controller->>Agent: chat(message)
    Agent->>Client: prompt().user(message).call()
    Client->>LLM: message + tool schemas
    LLM-->>Client: tool_call getOrderDetails("X")
    Client->>Tools: getOrderDetails("X")
    Tools->>Service: findById("X")
    Service->>DB: select by UUID
    DB-->>Service: order row
    Service-->>Tools: Optional<Order>
    Tools-->>Client: OrderDto
    Client->>LLM: tool result
    LLM-->>Client: natural-language response
    Client-->>Agent: text
    Agent-->>Controller: text
    Controller-->>User: 200 response
```

### 5.2 Refund flow

```mermaid
sequenceDiagram
    participant User
    participant LLM as Ollama (qwen2.5:3b)
    participant Tools as OrderTools
    participant Service as OrderService

    User->>LLM: "Refund order X"
    LLM->>Tools: getOrderDetails("X")
    Tools->>Service: findById("X")
    Service-->>Tools: Order(status, refunded)
    Tools-->>LLM: OrderDto

    alt eligible (DELIVERED and refunded=false)
        LLM->>Tools: processRefund("X")
        Tools->>Service: processRefund("X")
        Service-->>Tools: RefundResult(success=true)
        Tools-->>LLM: success message
    else ineligible
        Service-->>Tools: RefundResult(success=false)
        Tools-->>LLM: rejection reason
    end

    LLM-->>User: final business response
```

## 6. Domain Rules

Refund policy enforced in `OrderService`:

- Order must exist
- Order status must be `DELIVERED`
- Order must not already be refunded

If any condition fails, refund is rejected with an explicit message.

## 7. Data Design

```mermaid
erDiagram
    ORDERS {
        UUID id PK
        VARCHAR customer_name
        VARCHAR status "PENDING | SHIPPED | DELIVERED"
        NUMERIC amount
        BOOLEAN refunded "DEFAULT FALSE"
        TIMESTAMP created_at
    }
```

## 8. Migration and Environment Lifecycle

Migration behavior:

- Flyway runs on application startup
- Migration scripts are loaded from `classpath:db/migration`
- Versioned scripts execute once per database state

Operational implication with Docker:

- `docker-compose.yml` uses named volume `ai-agent-postgres-data_v1`
- Existing volume keeps `flyway_schema_history`, so old migrations do not rerun on restart
- To rerun from scratch, delete volume (`docker compose down -v`)

## 9. Component Responsibilities

- `ChatController`: API contract and exception mapping
- `SupportAgent`: orchestration boundary around `ChatClient`
- `AgentConfig`: system prompt + default tool registration
- `OrderTools`: LLM-callable methods and DTO outputs
- `OrderService`: transaction + policy enforcement
- `OrderRepository`: persistence abstraction

## 10. Security and Compliance Controls

- LLM has no direct SQL access; only approved tools are callable
- Business policies executed server-side in Java
- Parameterized data access via repository methods
- Typed method signatures reduce injection risk

## 11. Non-Functional Considerations

- Observability: structured logs across controller, service, and tools
- Reliability: health checks in `docker-compose.yml` for PostgreSQL and Ollama
- Portability: local-first stack for development and demos
- Extensibility: add new tools without changing the API contract

## 12. Extension Pattern

To add a new business capability:

1. Add a new method in `OrderTools` or create a new `*Tools` class
2. Add/adjust service-layer rule handling
3. Register tool bean in `AgentConfig` via `.defaultTools(...)`
4. Add a new Flyway migration if schema/data changes are needed
5. Update `README.md` and this design document with use cases and constraints

## 13. Suggested KPIs for Business Tracking

- Containment rate (requests solved without human transfer)
- Median response time per request
- Refund approval/rejection ratio by policy reason
- Repeat contact rate for the same order query
- Tool-call success rate and error rate
