# Supply Chain Order Processing System

A production-ready, microservices-based B2B Order Management backend built with Java 17, Spring Boot 3.x, PostgreSQL, and RabbitMQ.

---

## Architecture Diagram

```
┌─────────────────────────────────────────────────────────────────────────┐
│                     SUPPLY CHAIN ORDER PROCESSING SYSTEM                 │
│                                                                           │
│   ┌──────────────────┐    REST     ┌──────────────────────┐              │
│   │   API Clients    │ ──────────► │   Order Service      │              │
│   │   (curl/Web)     │             │   :8081              │              │
│   └──────────────────┘             │                      │              │
│                                    │  POST /orders        │              │
│   ┌──────────────────┐             │  GET  /orders/{id}   │──────────────┤
│   │  Swagger UI      │ ◄─────────  │  GET  /orders        │   REST +     │
│   │  :8081/swagger   │             │  PATCH /orders/{id}  │   Circuit    │
│   │  :8082/swagger   │             │       /status        │   Breaker    │
│   │  :8083/swagger   │             └──────────────────────┘              │
│   └──────────────────┘                       │    │                      │
│                                              │    │ Publish              │
│                                              │    │ Events               │
│   ┌──────────────────┐             ┌─────────▼────▼────────┐             │
│   │  Inventory       │◄────────────│      RabbitMQ          │            │
│   │  Service :8082   │  Consume    │   orders.exchange      │            │
│   │                  │  order.     │   (Topic Exchange)     │            │
│   │ GET  /inventory  │  cancelled  │                        │            │
│   │ PUT  /reserve    │             │  ┌─────────────────┐   │            │
│   │ PUT  /release    │             │  │ inventory.queue │   │            │
│   └──────────────────┘             │  │  order.cancelled│   │            │
│           │                        │  └─────────────────┘   │            │
│           │                        │                        │            │
│   ┌───────▼──────────┐             │  ┌──────────────────┐  │            │
│   │   PostgreSQL     │◄────────────│  │notification.queue│  │            │
│   │   inventorydb    │  Consume    │  │ order.created    │  │            │
│   └──────────────────┘  order.     │  │ order.shipped    │  │            │
│                         created &  │  └──────────────────┘  │            │
│   ┌──────────────────┐  shipped    └────────────────────────┘            │
│   │  Notification    │◄────────────────────────────────────              │
│   │  Service :8083   │                                                    │
│   │                  │                                                    │
│   │ GET /notifications│             ┌──────────────────────┐             │
│   │     /{customerId}│             │   RabbitMQ Mgmt UI    │             │
│   └──────────────────┘             │   localhost:15672     │             │
│           │                        └──────────────────────┘             │
│   ┌───────▼──────────┐                                                    │
│   │   PostgreSQL     │                                                    │
│   │   notificationdb │                                                    │
│   └──────────────────┘                                                    │
│                                                                           │
│   ┌──────────────────┐                                                    │
│   │   PostgreSQL     │                                                    │
│   │   orderdb        │                                                    │
│   └──────────────────┘                                                    │
└─────────────────────────────────────────────────────────────────────────┘

RabbitMQ Routing:
  Exchange:  orders.exchange (TopicExchange)
  ┌─────────────────────┬─────────────────┬────────────────────────────┐
  │ Routing Key         │ Queue           │ Consumer                   │
  ├─────────────────────┼─────────────────┼────────────────────────────┤
  │ order.created       │ notification.   │ Notification Service       │
  │ order.shipped       │ queue           │                            │
  ├─────────────────────┼─────────────────┼────────────────────────────┤
  │ order.cancelled     │ inventory.queue │ Inventory Service          │
  └─────────────────────┴─────────────────┴────────────────────────────┘
```

---

## Project Structure

```
supply-chain-system/
├── docker-compose.yml
├── init-db.sh
├── README.md
├── order-service/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/supplychain/orderservice/
│       │   ├── OrderServiceApplication.java
│       │   ├── entity/          Order.java, OrderStatus.java
│       │   ├── dto/             CreateOrderRequest.java, OrderResponse.java, ...
│       │   ├── repository/      OrderRepository.java
│       │   ├── service/         OrderService.java
│       │   ├── client/          InventoryClient.java
│       │   ├── controller/      OrderController.java, HealthController.java
│       │   ├── config/          RabbitMQConfig.java, ResilienceConfig.java, ...
│       │   ├── event/           OrderCreatedEvent.java, OrderShippedEvent.java, ...
│       │   └── exception/       GlobalExceptionHandler.java, ...
│       └── resources/
│           └── application.yml
├── inventory-service/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/supplychain/inventoryservice/
│       │   ├── InventoryServiceApplication.java
│       │   ├── entity/          Inventory.java
│       │   ├── dto/             InventoryResponse.java, ReserveRequest.java, ...
│       │   ├── repository/      InventoryRepository.java
│       │   ├── service/         InventoryService.java
│       │   ├── listener/        OrderEventListener.java
│       │   ├── controller/      InventoryController.java
│       │   ├── config/          RabbitMQConfig.java, OpenApiConfig.java
│       │   ├── event/           OrderCancelledEvent.java
│       │   ├── exception/       GlobalExceptionHandler.java, ...
│       │   └── DataInitializer.java
│       └── resources/
│           └── application.yml
├── notification-service/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/supplychain/notificationservice/
│       │   ├── NotificationServiceApplication.java
│       │   ├── entity/          Notification.java
│       │   ├── dto/             NotificationResponse.java, ApiResponse.java
│       │   ├── repository/      NotificationRepository.java
│       │   ├── service/         NotificationService.java
│       │   ├── listener/        OrderEventListener.java
│       │   ├── controller/      NotificationController.java
│       │   ├── config/          RabbitMQConfig.java, OpenApiConfig.java
│       │   └── exception/       GlobalExceptionHandler.java
│       └── resources/
│           └── application.yml
└── supply-chain-ui/
    ├── package.json
    ├── vite.config.js
    ├── index.html
    └── src/
        ├── App.jsx
        ├── index.css
        ├── api/                 client.js
        └── components/          Dashboard.jsx, InventoryPanel.jsx, NotificationsPanel.jsx, OrdersPanel.jsx, Sidebar.jsx
```

---

## Prerequisites

| Tool           | Version       |
|----------------|---------------|
| Docker         | 24.x+         |
| Docker Compose | 2.x+          |
| Java (build)   | 17+ (optional — only needed if building locally) |
| Maven (build)  | 3.9+ (optional) |
| Node.js / npm  | 18+ (needed for frontend UI) |
| curl           | Any           |

---

## Quick Start

### 1. Clone / Navigate to Project

```bash
cd supply-chain-system
```

### 2. Build and Start All Backend Services

```bash
docker-compose up --build -d
```

> First run takes ~3-5 minutes to pull images and build JARs.

### 3. Start the Frontend UI

```bash
cd supply-chain-ui
npm install
npm run dev
```

The frontend dashboard will be available at [http://localhost:3000](http://localhost:3000) with a premium amber terminal design.

### 4. Verify All Services Are Up

```bash
docker-compose ps
```

Expected output: all 5 containers (postgres, rabbitmq, order-service, inventory-service, notification-service) with status `healthy` or `running`.

### 5. Check Service Health via CLI

```bash
curl http://localhost:8081/actuator/health
curl http://localhost:8082/actuator/health
curl http://localhost:8083/actuator/health
```

---

## API Documentation (Swagger UI)

| Service              | Swagger URL                                    |
|----------------------|------------------------------------------------|
| Order Service        | http://localhost:8081/swagger-ui/index.html    |
| Inventory Service    | http://localhost:8082/swagger-ui/index.html    |
| Notification Service | http://localhost:8083/swagger-ui/index.html    |
| RabbitMQ Mgmt        | http://localhost:15672 (guest/guest)           |

---

## Frontend Dashboard (React + Vite)

A modern, industrial amber terminal UI (inspired by command centers and retro-futuristic monitors) is included for intuitive interaction with the microservices.

### Features
- **Real-time Service Status**: Microservice health indicators (LED indicators querying actuator endpoints).
- **Dashboard Metrics**: Global indicators for total orders, pending orders, and shipped percentages.
- **Order Management**: Form to submit new orders, and an active listing with state transitions (PENDING -> CONFIRMED -> SHIPPED / CANCELLED).
- **Inventory Control**: Live stock tables with search filters and a quick stock reservation utility.
- **Audit Notifications**: Event listener visualization showing published notifications for any customer ID.


---

## Sample curl Commands

### Order Service Endpoints

#### Create an Order (POST /api/v1/orders)

```bash
curl -X POST http://localhost:8081/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "CUST-001",
    "productId": "PROD-001",
    "quantity": 2
  }'
```

**Response (201 Created):**
```json
{
  "success": true,
  "data": {
    "id": 1,
    "customerId": "CUST-001",
    "productId": "PROD-001",
    "quantity": 2,
    "status": "CONFIRMED",
    "createdAt": "2024-01-15T10:30:00",
    "updatedAt": null
  },
  "message": "Order created successfully",
  "timestamp": "2024-01-15T10:30:00"
}
```

#### Get Order by ID (GET /api/v1/orders/{id})

```bash
curl http://localhost:8081/api/v1/orders/1
```

#### Get All Orders (GET /api/v1/orders)

```bash
curl http://localhost:8081/api/v1/orders
```

#### Update Order Status — Ship Order (PATCH /api/v1/orders/{id}/status)

```bash
curl -X PATCH http://localhost:8081/api/v1/orders/1/status \
  -H "Content-Type: application/json" \
  -d '{"status": "SHIPPED"}'
```

#### Cancel an Order

```bash
curl -X PATCH http://localhost:8081/api/v1/orders/1/status \
  -H "Content-Type: application/json" \
  -d '{"status": "CANCELLED"}'
```

---

### Inventory Service Endpoints

#### Check Inventory for a Product (GET /api/v1/inventory/{productId})

```bash
curl http://localhost:8082/api/v1/inventory/PROD-001
```

**Response:**
```json
{
  "success": true,
  "data": {
    "productId": "PROD-001",
    "productName": "Premium Laptop",
    "availableStock": 100,
    "reservedStock": 0,
    "totalStock": 100
  },
  "message": "Inventory retrieved",
  "timestamp": "2024-01-15T10:30:00"
}
```

#### Reserve Stock (PUT /api/v1/inventory/{productId}/reserve)

```bash
curl -X PUT http://localhost:8082/api/v1/inventory/PROD-001/reserve \
  -H "Content-Type: application/json" \
  -d '{"quantity": 5}'
```

#### Release Stock (PUT /api/v1/inventory/{productId}/release)

```bash
curl -X PUT http://localhost:8082/api/v1/inventory/PROD-001/release \
  -H "Content-Type: application/json" \
  -d '{"quantity": 5}'
```

---

### Notification Service Endpoints

#### Get Notifications for a Customer (GET /api/v1/notifications/{customerId})

```bash
curl http://localhost:8083/api/v1/notifications/CUST-001
```

**Response:**
```json
{
  "success": true,
  "data": [
    {
      "id": 1,
      "recipientId": "CUST-001",
      "message": "Your order #1 for product PROD-001 (qty: 2) has been confirmed.",
      "eventType": "ORDER_CREATED",
      "orderId": "1",
      "timestamp": "2024-01-15T10:30:01",
      "delivered": false
    }
  ],
  "message": "Notifications retrieved",
  "timestamp": "2024-01-15T10:30:05"
}
```

#### Get Notification Count for a Customer

```bash
curl http://localhost:8083/api/v1/notifications/CUST-001/count
```

---

## End-to-End Flow Example

```bash
# 1. Check inventory before ordering
curl http://localhost:8082/api/v1/inventory/PROD-002

# 2. Place an order
ORDER=$(curl -s -X POST http://localhost:8081/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{"customerId":"CUST-100","productId":"PROD-002","quantity":3}')
echo $ORDER
ORDER_ID=$(echo $ORDER | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2)

# 3. Check inventory was decremented
curl http://localhost:8082/api/v1/inventory/PROD-002

# 4. Ship the order
curl -X PATCH http://localhost:8081/api/v1/orders/$ORDER_ID/status \
  -H "Content-Type: application/json" \
  -d '{"status": "SHIPPED"}'

# 5. Check notifications
curl http://localhost:8083/api/v1/notifications/CUST-100
```

---

## Sample Products (Pre-seeded)

| Product ID | Product Name       | Initial Stock |
|------------|--------------------|---------------|
| PROD-001   | Premium Laptop     | 100           |
| PROD-002   | Wireless Mouse     | 500           |
| PROD-003   | USB-C Hub          | 250           |
| PROD-004   | Mechanical Keyboard| 75            |
| PROD-005   | 4K Monitor         | 50            |
| PROD-006   | Webcam HD          | 200           |
| PROD-007   | Desk Lamp          | 300           |
| PROD-008   | Standing Desk      | 30            |
| PROD-009   | Office Chair       | 40            |
| PROD-010   | Headset Pro        | 150           |

---

## Error Responses

All services return consistent JSON error responses:

```json
{
  "success": false,
  "data": null,
  "message": "Order not found with id: 999",
  "timestamp": "2024-01-15T10:30:00"
}
```

| Status | Scenario                                      |
|--------|-----------------------------------------------|
| 400    | Validation error (missing/invalid fields)     |
| 404    | Order/Product not found                       |
| 409    | Insufficient stock / Optimistic lock conflict |
| 429    | Rate limit exceeded (>100 req/min on POST /orders) |
| 500    | Internal server error                         |

---

## Configuration Overview

### HikariCP Connection Pool

Each service is configured for high-throughput (500+ orders/min):

| Service              | Max Pool Size | Min Idle |
|----------------------|---------------|----------|
| Order Service        | 20            | 5        |
| Inventory Service    | 20            | 5        |
| Notification Service | 15            | 3        |

### Circuit Breaker (Order Service → Inventory Service)

| Config                         | Value |
|--------------------------------|-------|
| Sliding Window Size            | 10    |
| Minimum Number of Calls        | 5     |
| Failure Rate Threshold         | 50%   |
| Wait Duration in Open State    | 10s   |
| Permitted Calls in Half-Open   | 3     |

### Rate Limiting (POST /orders)

- **Max**: 100 requests per minute per customer
- Uses Bucket4j token bucket algorithm
- Returns 429 Too Many Requests when exceeded

---

## Stopping & Cleanup

```bash
# Stop all services
docker-compose down

# Stop and remove all data (WARNING: deletes all database data)
docker-compose down -v

# View logs
docker-compose logs -f order-service
docker-compose logs -f inventory-service
docker-compose logs -f notification-service
docker-compose logs -f rabbitmq
```

---

## Monitoring

| Endpoint                                          | Description                 |
|---------------------------------------------------|-----------------------------|
| http://localhost:8081/actuator/health             | Order Service health        |
| http://localhost:8081/actuator/metrics            | Metrics                     |
| http://localhost:8081/actuator/circuitbreakers    | Circuit breaker state       |
| http://localhost:8082/actuator/health             | Inventory Service health    |
| http://localhost:8083/actuator/health             | Notification Service health |
| http://localhost:15672                            | RabbitMQ Management UI      |

---

## License

MIT License — Free to use for commercial and personal projects.
