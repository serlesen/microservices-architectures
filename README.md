# Microservices Architecture — Backend

> Project by **Sergio Lema** — [YouTube: The Dev World](https://www.youtube.com/@thedevworld) · [Blog: sergiolema.dev](https://sergiolema.dev)

A Spring Boot REST API demonstrating a layered microservices-style architecture with three domains: **Products**, **Orders**, and **Payments**. Data is stored in-memory using `ConcurrentHashMap`, requiring no external database.

## Tech Stack

- Java 21
- Spring Boot 4.x (Web MVC)
- JUnit 5 + Mockito (tests)

## Project Structure

```
src/main/java/com/sergio/microservices/backend/
│
├── entities/               Plain Java domain objects
│   ├── Product.java          id, name, description, price, stock, inventoryStatus
│   ├── Order.java            id, productId, quantity, totalPrice, status, createdAt
│   ├── Payment.java          id, orderId, amount, status, paymentMethod, createdAt
│   ├── OrderSagaState.java   sagaId, orderId, status (SagaStatus), lastError
│   ├── SagaStatus.java       STARTED → INVENTORY_RESERVED → PAYMENT_COMPLETED → ORDER_COMPLETED | COMPENSATED
│   └── ShippingTask.java     sagaId, orderId, attempt (retry context)
│
├── dtos/                   Data Transfer Objects (Java records)
│   ├── ProductDTO.java
│   ├── OrderDTO.java
│   ├── PaymentDTO.java
│   ├── CreateProductRequest.java
│   ├── CreateOrderRequest.java
│   ├── CreatePaymentRequest.java
│   ├── PlaceOrderRequest.java  productId, quantity, amount, paymentMethod
│   └── SagaStateDTO.java       sagaId, orderId, status, lastError
│
├── repositories/           In-memory persistence (ConcurrentHashMap + AtomicLong)
│   ├── Repository.java           Generic interface: save, findById, findAll, deleteById
│   ├── ProductRepository.java
│   ├── OrderRepository.java
│   ├── PaymentRepository.java
│   └── OrderSagaStateRepository.java
│
├── services/               Business logic
│   ├── ProductService.java
│   ├── OrderService.java         Validates stock, deducts on order creation
│   ├── PaymentService.java       Confirms the order after payment; charge() for saga
│   ├── InventoryService.java     reserve() / release() / confirm() with Semantic Lock
│   ├── ShippingService.java      schedule() + background retry processor
│   ├── RetryQueue.java           In-memory LinkedBlockingQueue for shipping retries
│   └── OrderSagaOrchestrator.java  State-machine saga: Compensatable → Pivot → Retriable
│
├── controllers/            REST controllers
│   ├── ProductController.java
│   ├── OrderController.java
│   ├── PaymentController.java
│   └── SagaController.java    POST /api/sagas/orders · GET /api/sagas · GET /api/sagas/{id}
│
└── BackendApplication.java

src/test/java/com/sergio/microservices/backend/
├── services/
│   ├── ProductServiceTest.java
│   ├── OrderServiceTest.java
│   ├── PaymentServiceTest.java
│   ├── InventoryServiceTest.java
│   └── OrderSagaOrchestratorTest.java
└── controllers/
    ├── ProductControllerTest.java
    ├── OrderControllerTest.java
    ├── PaymentControllerTest.java
    └── SagaControllerTest.java
```

## Business Rules

- **Creating an order** requires the product to exist and have sufficient stock. Stock is decremented automatically.
- **Creating a payment** requires the order to exist. The order status is set to `CONFIRMED` automatically upon successful payment.
- Order statuses: `PENDING` → `CONFIRMED` / `CANCELLED`
- Payment statuses: `PENDING`, `COMPLETED`, `FAILED`

## Running the Application

**Prerequisites:** Java 21+

```bash
./mvnw spring-boot:run
```

The API will be available at `http://localhost:8080`.

## API Reference

### Products — `/api/products`

| Method | Path               | Description        | Body                          |
|--------|--------------------|--------------------|-------------------------------|
| POST   | `/api/products`    | Create a product   | `CreateProductRequest`        |
| GET    | `/api/products`    | List all products  | —                             |
| GET    | `/api/products/{id}` | Get by ID        | —                             |
| PUT    | `/api/products/{id}` | Update a product | `CreateProductRequest`        |
| DELETE | `/api/products/{id}` | Delete a product | —                             |

**CreateProductRequest**
```json
{
  "name": "Laptop",
  "description": "A powerful laptop",
  "price": 999.99,
  "stock": 10
}
```

### Orders — `/api/orders`

| Method | Path                      | Description         | Body / Params              |
|--------|---------------------------|---------------------|----------------------------|
| POST   | `/api/orders`             | Create an order     | `CreateOrderRequest`       |
| GET    | `/api/orders`             | List all orders     | —                          |
| GET    | `/api/orders/{id}`        | Get by ID           | —                          |
| PATCH  | `/api/orders/{id}/status` | Update order status | `?status=CONFIRMED`        |
| DELETE | `/api/orders/{id}`        | Delete an order     | —                          |

**CreateOrderRequest**
```json
{
  "productId": 1,
  "quantity": 2
}
```

### Payments — `/api/payments`

| Method | Path                 | Description        | Body                      |
|--------|----------------------|--------------------|---------------------------|
| POST   | `/api/payments`      | Create a payment   | `CreatePaymentRequest`    |
| GET    | `/api/payments`      | List all payments  | —                         |
| GET    | `/api/payments/{id}` | Get by ID          | —                         |
| DELETE | `/api/payments/{id}` | Delete a payment   | —                         |

**CreatePaymentRequest**
```json
{
  "orderId": 1,
  "paymentMethod": "CREDIT_CARD"
}
```

### Example Flow

```bash
# 1. Create a product
curl -X POST http://localhost:8080/api/products \
  -H "Content-Type: application/json" \
  -d '{"name":"Laptop","description":"A powerful laptop","price":999.99,"stock":10}'

# 2. Place an order (stock is decremented automatically)
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{"productId":1,"quantity":2}'

# 3. Pay for the order (order status becomes CONFIRMED)
curl -X POST http://localhost:8080/api/payments \
  -H "Content-Type: application/json" \
  -d '{"orderId":1,"paymentMethod":"CREDIT_CARD"}'
```

## Running the Tests

```bash
./mvnw test
```

### Test Coverage

**Service tests** use pure unit testing with Mockito (`@ExtendWith(MockitoExtension.class)`), mocking the repository layer:

| Test class                    | Scenarios covered                                                                            |
|-------------------------------|----------------------------------------------------------------------------------------------|
| `ProductServiceTest`          | Create, findById (found/not found), findAll, update (found/not found), delete               |
| `OrderServiceTest`            | Create with stock deduction, product not found, insufficient stock, status update, delete   |
| `PaymentServiceTest`          | `charge()` happy path / FAIL method / order not found; `create()`, findById, findAll, delete |
| `InventoryServiceTest`        | reserve (happy / already locked / insufficient stock / not found), release, confirm         |
| `OrderSagaOrchestratorTest`   | Happy path, payment failure → compensation, inventory failure, shipping failure → retry     |

**Controller tests** use `@WebMvcTest` with `MockMvc`, mocking the service layer:

| Test class             | Scenarios covered                                                              |
|------------------------|--------------------------------------------------------------------------------|
| `ProductControllerTest` | All endpoints — 201, 200, 204, 404 responses                                 |
| `OrderControllerTest`   | All endpoints — including 400 on invalid order, PATCH status                 |
| `PaymentControllerTest` | All endpoints — including 400 on invalid payment                             |
| `SagaControllerTest`    | POST (completed + compensated), GET list, GET by ID (found/not found)        |


---

## Episode 1 - Event-Driven Architecture with AWS EventBridge

[Youtube video](https://youtu.be/PzzH-1y5yzE)

This project demonstrates **choreography-based EDA** using AWS EventBridge and SQS. When an order is placed, the Order Service publishes an `OrderPlaced` event to EventBridge. The Payment Service reacts to that event independently — no direct HTTP call between services.

```
POST /api/orders
      │
      ▼
 OrderService
      │  saves order
      │  publishes OrderPlacedEvent
      ▼
 EventBridge (orders-bus)
      │
      │  Rule: source="com.sergio.orderservice"
      │         detail-type="OrderPlaced"
      ▼
 SQS (payment-events-queue)
      │
      ▼
 PaymentSqsListener  (polls every 5s)
      │  unwraps EventBridge envelope
      ▼
 PaymentEventConsumer
      │  idempotency check
      │  saves Payment record
      └─ marks event as processed
```

### New packages

| Package | Role |
|---|---|
| `events/` | Shared event contracts — `OrderPlacedEvent`, `EventBridgeEnvelope` |
| `eventbridge/` | Producer — `EventBridgeConfig`, `OrderEventPublisher` |
| `sqs/` | Consumer — `SqsConfig`, `PaymentSqsListener`, `PaymentEventConsumer`, `ProcessedEventRepository` |

### Key concepts implemented

**Choreography over orchestration** — `OrderService` publishes a fact (`OrderPlaced`) and moves on. It has zero knowledge of who consumes it. A new team can subscribe to the same event without touching the Order Service.

**Fire-and-forget producer** — `OrderEventPublisher` calls `putEvents` and returns. It does not wait for payment to complete.

**Tolerant reader** — `OrderPlacedEvent` is annotated with `@JsonIgnoreProperties(ignoreUnknown = true)`. Consumers do not fail when the producer adds new fields.

**Idempotent consumer** — `PaymentEventConsumer` checks the EventBridge event `id` against `ProcessedEventRepository` before doing any work. Because EventBridge + SQS guarantees *at-least-once* delivery, the same event can arrive more than once. The idempotency check ensures the payment is only created once.

**Acknowledgement on success only** — `PaymentSqsListener` calls `deleteMessage` only after `PaymentEventConsumer` succeeds. If processing throws, the message stays in SQS and is redelivered after the visibility timeout expires.

### Local setup with LocalStack

```bash
# Start LocalStack
docker run -p 4566:4566 localstack/localstack

# Create the EventBridge custom bus
awslocal events create-event-bus --name orders-bus

# Create the SQS queue
awslocal sqs create-queue --queue-name payment-events-queue

# Get the queue ARN
QUEUE_ARN=$(awslocal sqs get-queue-attributes \
  --queue-url http://localhost:4566/000000000000/payment-events-queue \
  --attribute-names QueueArn --query 'Attributes.QueueArn' --output text)

# Create a rule that matches OrderPlaced events
awslocal events put-rule \
  --name OrderPlacedToPayment \
  --event-bus-name orders-bus \
  --event-pattern '{"source":["com.sergio.orderservice"],"detail-type":["OrderPlaced"]}' \
  --state ENABLED

# Route matching events to the SQS queue
awslocal events put-targets \
  --rule OrderPlacedToPayment \
  --event-bus-name orders-bus \
  --targets "[{\"Id\":\"PaymentQueue\",\"Arn\":\"$QUEUE_ARN\"}]"

# Start the application
./mvnw spring-boot:run
```

Then place an order — the payment is created automatically via the event:

```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{"productId":1,"quantity":2}'
```

### Configuration (`application.properties`)

| Property | Default | Description |
|---|---|---|
| `aws.endpoint-override` | `http://localhost:4566` | Set to blank for real AWS |
| `aws.eventbridge.bus-name` | `orders-bus` | EventBridge custom bus name |
| `aws.sqs.payment-queue-url` | LocalStack URL | SQS queue URL for the consumer |


## Episode 2 - Saga Pattern

[Youtube video](https://youtu.be/_AuciupqGjk)

A **Saga** is a pattern for managing distributed transactions across services when a global ACID transaction is not possible. Instead of a single atomic commit, a Saga is a sequence of local transactions — each with a defined **compensating transaction** to undo it if something fails downstream.

This episode implements the **Orchestrator-based Saga** using an explicit state machine. One central class (`OrderSagaOrchestrator`) owns the entire flow and decides what to do at each step.

### The three transaction types

A Saga flow is divided into three categories of transactions, ordered around a **Pivot Point**:

| Type | Definition | Example |
|---|---|---|
| **Compensatable** | Can be undone if a later step fails | Reserve inventory |
| **Pivot** | Point of No Return — once this succeeds, the saga must complete forward | Charge payment |
| **Retriable** | Comes after the Pivot — cannot fail permanently, must be retried until success | Schedule shipping |

The rule is simple: if something fails **before or at** the Pivot, run compensating transactions to undo everything. If something fails **after** the Pivot, never undo — retry until it succeeds.

### Saga state machine

```
POST /api/sagas/orders
        │
        ▼
 OrderSagaOrchestrator
        │
        │──── [STARTED]
        │
        ├─ 1. InventoryService.reserve()    ← COMPENSATABLE
        │      Sets product status to LOCKED_BY_SAGA (Semantic Lock)
        │      Deducts stock
        │
        │──── [INVENTORY_RESERVED]
        │
        ├─ 2. PaymentService.charge()       ← PIVOT (Point of No Return)
        │
        │──── [PAYMENT_COMPLETED]
        │
        ├─ 3. ShippingService.schedule()    ← RETRIABLE
        │      InventoryService.confirm()   (unlocks LOCKED_BY_SAGA)
        │
        │──── [ORDER_COMPLETED]
        │
        └─ On failure:
              if status == INVENTORY_RESERVED  →  release inventory  →  [COMPENSATED]
              if status == PAYMENT_COMPLETED   →  enqueue retry       →  (no refund)
              else                             →                          [INVENTORY_FAILED]
```

### Key concepts implemented

**Compensating transactions** — `InventoryService.release()` is the explicit undo for `reserve()`. It restores the stock count and removes the semantic lock. It is only triggered when the failure happens before (or at) the Pivot.

**Semantic Lock** — Instead of simply decrementing stock, `reserve()` marks the product as `LOCKED_BY_SAGA`. Any other process that tries to reserve the same product will see the lock and fail fast rather than operating on dirty data. This is how Sagas compensate for the lack of database-level isolation (Sagas are **ACD**, not **ACID** — they sacrifice the **I**).

**Pivot point** — `PaymentService.charge()` is the point of no return. Once a payment is settled, it cannot be rolled back through the saga. If shipping fails after a successful payment, the saga does **not** issue a refund — it retries.

**Retriable transactions** — `ShippingService` failures after the Pivot are enqueued in `RetryQueue` and processed by a background thread. The shipping step is retried up to 3 times and the saga state is updated to `ORDER_COMPLETED` on success.

**Durable saga state** — `OrderSagaState` is persisted (in-memory here, database in production) after every step. If the process crashes mid-saga, the state survives and a recovery job can resume from the last known status.

### Trigger a saga

```bash
# 1. Create a product first
curl -X POST http://localhost:8080/api/products \
  -H "Content-Type: application/json" \
  -d '{"name":"Laptop","description":"A powerful laptop","price":999.99,"stock":10}'

# 2. Place an order via the saga (happy path)
curl -X POST http://localhost:8080/api/sagas/orders \
  -H "Content-Type: application/json" \
  -d '{"productId":1,"quantity":2,"amount":1999.98,"paymentMethod":"CREDIT_CARD"}'

# 3. Simulate a payment failure (inventory will be automatically released)
curl -X POST http://localhost:8080/api/sagas/orders \
  -H "Content-Type: application/json" \
  -d '{"productId":1,"quantity":2,"amount":1999.98,"paymentMethod":"FAIL"}'

# 4. Inspect saga states
curl http://localhost:8080/api/sagas
curl http://localhost:8080/api/sagas/{sagaId}
```

### Saga API — `/api/sagas`

| Method | Path | Description | Body |
|---|---|---|---|
| POST | `/api/sagas/orders` | Execute a new order saga | `PlaceOrderRequest` |
| GET | `/api/sagas` | List all saga states | — |
| GET | `/api/sagas/{sagaId}` | Get a saga state by ID | — |

**PlaceOrderRequest**
```json
{
  "productId": 1,
  "quantity": 2,
  "amount": 1999.98,
  "paymentMethod": "CREDIT_CARD"
}
```

**Response (SagaStateDTO)**
```json
{
  "sagaId": "a1b2c3d4-...",
  "orderId": 1,
  "status": "ORDER_COMPLETED",
  "lastError": null
}
```

Possible `status` values: `STARTED`, `INVENTORY_RESERVED`, `PAYMENT_COMPLETED`, `ORDER_COMPLETED`, `INVENTORY_FAILED`, `COMPENSATED`.

## Author

**Sergio Lema**

- YouTube: [The Dev World](https://www.youtube.com/@TheDevWorldbySergioLema)
- Blog: [sergiolema.dev](https://sergiolema.dev)
