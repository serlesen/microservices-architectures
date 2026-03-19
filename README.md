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
│   ├── Product.java          id, name, description, price, stock
│   ├── Order.java            id, productId, quantity, totalPrice, status, createdAt
│   └── Payment.java          id, orderId, amount, status, paymentMethod, createdAt
│
├── dtos/                   Data Transfer Objects (Java records)
│   ├── ProductDTO.java
│   ├── OrderDTO.java
│   ├── PaymentDTO.java
│   ├── CreateProductRequest.java
│   ├── CreateOrderRequest.java
│   └── CreatePaymentRequest.java
│
├── repositories/           In-memory persistence (ConcurrentHashMap + AtomicLong)
│   ├── Repository.java       Generic interface: save, findById, findAll, deleteById
│   ├── ProductRepository.java
│   ├── OrderRepository.java
│   └── PaymentRepository.java
│
├── services/               Business logic
│   ├── ProductService.java
│   ├── OrderService.java     Validates stock, deducts on order creation
│   └── PaymentService.java   Confirms the order after payment
│
├── controllers/            REST controllers
│   ├── ProductController.java
│   ├── OrderController.java
│   └── PaymentController.java
│
└── BackendApplication.java

src/test/java/com/sergio/microservices/backend/
├── services/
│   ├── ProductServiceTest.java
│   ├── OrderServiceTest.java
│   └── PaymentServiceTest.java
└── controllers/
    ├── ProductControllerTest.java
    ├── OrderControllerTest.java
    └── PaymentControllerTest.java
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

| Test class          | Scenarios covered                                                              |
|---------------------|--------------------------------------------------------------------------------|
| `ProductServiceTest` | Create, findById (found/not found), findAll, update (found/not found), delete |
| `OrderServiceTest`   | Create with stock deduction, product not found, insufficient stock, status update, delete |
| `PaymentServiceTest` | Create with order confirmation, order not found, findById, findAll, delete    |

**Controller tests** use `@WebMvcTest` with `MockMvc`, mocking the service layer:

| Test class             | Scenarios covered                                          |
|------------------------|------------------------------------------------------------|
| `ProductControllerTest` | All endpoints — 201, 200, 204, 404 responses             |
| `OrderControllerTest`   | All endpoints — including 400 on invalid order, PATCH status |
| `PaymentControllerTest` | All endpoints — including 400 on invalid payment         |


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

## Author

**Sergio Lema**

- YouTube: [The Dev World](https://www.youtube.com/@TheDevWorldbySergioLema)
- Blog: [sergiolema.dev](https://sergiolema.dev)
