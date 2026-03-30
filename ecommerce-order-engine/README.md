# 🛒 Distributed E-Commerce Order Engine

> A robust, concurrent, event-driven backend simulation for a real-world e-commerce platform — built as a menu-driven Java CLI application for the Hackathon Technical Assessment.

---

## 📌 Table of Contents

- [Overview](#overview)
- [Architecture](#architecture)
- [Features](#features)
- [Project Structure](#project-structure)
- [Design Approach](#design-approach)
- [Assumptions](#assumptions)
- [How to Run](#how-to-run)
- [CLI Menu Reference](#cli-menu-reference)
- [Coupon Codes](#coupon-codes)
- [Tech Stack](#tech-stack)

---

## Overview

Modern e-commerce platforms like Amazon, Flipkart, and Meesho handle millions of orders per day. Behind the scenes, they deal with:

- Multiple users competing for the same product stock
- Inventory conflicts and overselling prevention
- Payment failures and automatic rollbacks
- Order lifecycle management and state transitions
- Real-time audit trails and fraud detection

This project simulates all of the above in a clean, modular Java application — demonstrating distributed system principles without requiring an actual distributed infrastructure.

---

## Architecture

```
┌─────────────────────────────────────────────────────────┐
│                    CLI Layer (Menu)                      │
│                  CommandLineApp.java                     │
└────────────────────────┬────────────────────────────────┘
                         │
┌────────────────────────▼────────────────────────────────┐
│                   Service Layer                          │
│  ProductService │ CartService │ OrderService             │
│  PaymentService │ ConcurrencySimulationService           │
└───┬─────────────┬──────────────┬───────────────┬────────┘
    │             │              │               │
┌───▼───┐  ┌─────▼────┐  ┌──────▼──────┐  ┌────▼──────┐
│Product│  │   Cart   │  │    Order    │  │  Payment  │
│  Repo │  │   Repo   │  │    Repo     │  │ (simulated│
└───────┘  └──────────┘  └─────────────┘  └───────────┘
    │
┌───▼──────────────────────────────────────────────────┐
│              Supporting Systems                       │
│  ProductLockManager │ StockReservationManager         │
│  TransactionManager │ OrderStateMachine               │
│  AuditLogger        │ EventBus                        │
│  DiscountService    │ FraudDetectionService           │
└──────────────────────────────────────────────────────┘
```

---

## Features

All 20 tasks from the problem statement are fully implemented:

| # | Feature | Description |
|---|---------|-------------|
| 1 | **Product Management** | Add products, prevent duplicate IDs, update stock, view inventory |
| 2 | **Multi-User Cart System** | Each user has an isolated cart; add, remove, update quantity |
| 3 | **Real-Time Stock Reservation** | Stock is reserved on add-to-cart, released on remove |
| 4 | **Concurrency Simulation** | Multiple threads compete for same product; only valid reservations succeed |
| 5 | **Order Placement Engine** | Atomic cart-to-order conversion (all-or-nothing) |
| 6 | **Payment Simulation** | Random success/failure (~30% failure rate by default) |
| 7 | **Transaction Rollback** | On any failure, all prior steps are automatically undone (LIFO) |
| 8 | **Order State Machine** | Enforces valid transitions: `CREATED → PENDING_PAYMENT → PAID → SHIPPED → DELIVERED` |
| 9 | **Discount & Coupon Engine** | Bulk discount, quantity discount, coupon codes, discount cap at 50% |
| 10 | **Inventory Alert System** | Low stock warnings; blocks purchase if stock = 0 |
| 11 | **Order Management** | View all orders, search by ID, filter by status |
| 12 | **Order Cancellation** | Cancel orders with stock restoration; blocks double-cancellation |
| 13 | **Return & Refund System** | Partial product returns; updates stock and order total |
| 14 | **Event-Driven System** | In-memory EventBus publishes domain events in sequence |
| 15 | **Reservation Expiry** | Reservations auto-release after configurable timeout |
| 16 | **Audit Logging** | Immutable, timestamped log of all system actions |
| 17 | **Fraud Detection** | Flags users with 3+ orders/minute or high-value orders (>₹10,000) |
| 18 | **Failure Injection** | Toggle 70% payment failure mode to test system resilience |
| 19 | **Idempotency Handling** | Duplicate order requests are detected and blocked |
| 20 | **Microservice Simulation** | Loosely coupled services with single responsibilities |

---

## Project Structure

```
ecommerce-order-engine/
│
├── src/main/java/com/project/ecommerce/
│   │
│   ├── Main.java                          # Entry point
│   │
│   ├── cli/
│   │   └── CommandLineApp.java            # Menu-driven CLI (14 options)
│   │
│   ├── service/                           # Core business logic
│   │   ├── ProductService.java
│   │   ├── CartService.java
│   │   ├── OrderService.java
│   │   ├── PaymentService.java
│   │   └── ConcurrencySimulationService.java
│   │
│   ├── model/                             # Domain entities
│   │   ├── Product.java
│   │   ├── Cart.java
│   │   ├── CartItem.java
│   │   ├── Order.java
│   │   ├── OrderItem.java
│   │   ├── Payment.java
│   │   └── OrderStatus.java              # Enum
│   │
│   ├── repository/                        # In-memory data access
│   │   ├── ProductRepository.java
│   │   ├── CartRepository.java
│   │   └── OrderRepository.java
│   │
│   ├── concurrency/                       # ⭐ Concurrency core
│   │   ├── ProductLockManager.java        # Per-product ReentrantLock
│   │   └── StockReservationManager.java   # Atomic stock reservation
│   │
│   ├── rollback/
│   │   └── TransactionManager.java        # LIFO rollback action stack
│   │
│   ├── state/
│   │   └── OrderStateMachine.java         # Valid transition enforcement
│   │
│   ├── discount/
│   │   └── DiscountService.java           # Bulk, quantity, coupon rules
│   │
│   ├── audit/
│   │   └── AuditLogger.java               # Immutable timestamped logs
│   │
│   ├── events/
│   │   └── EventBus.java                  # In-memory event publishing
│   │
│   ├── fraud/
│   │   └── FraudDetectionService.java     # Rate + value based detection
│   │
│   └── util/
│       ├── Constants.java                 # Configuration constants
│       └── IdGenerator.java              # Thread-safe ID generation
│
├── src/main/resources/
│   └── application.properties            # App configuration
│
├── pom.xml                               # Maven build config
└── README.md
```

---

## Design Approach

### Singleton Services
Every service uses the Singleton pattern (`getInstance()`), ensuring a single consistent state across the entire application without dependency injection overhead.

### Thread-Safe Concurrency
Stock reservations use a two-layer approach:
- **`ProductLockManager`** — assigns a `ReentrantLock` per product, preventing race conditions across threads
- **`AtomicInteger` with CAS** — `compareAndSet` operations on `reservedStock` ensure no overselling even under high contention

### Transaction Rollback (LIFO)
`TransactionManager` maintains a stack of `Runnable` rollback actions. When a failure occurs at any step (e.g., payment declined), all prior actions (stock lock, order creation) are undone in reverse order — simulating database transaction semantics.

### Order State Machine
`OrderStateMachine` uses a `Map<OrderStatus, Set<OrderStatus>>` to declare all valid transitions. Any attempt to jump to an invalid state is rejected with a clear error message. This prevents logical inconsistencies in the order lifecycle.

### Event-Driven Design
`EventBus` decouples producers (OrderService, PaymentService) from consumers. Events are published with a type and payload, logged immutably, and processed in sequence — ensuring order of execution.

### Microservice Separation
Each service owns exactly one domain responsibility and communicates only through well-defined method calls, mirroring a microservices architecture within a monolithic process.

---

## Assumptions

| Area | Assumption |
|------|-----------|
| Persistence | All data is in-memory; state resets on application restart |
| Payment | ~30% failure rate by default; 70% in failure injection mode |
| Fraud | Flags users with ≥3 orders/minute or order value ≥ ₹10,000 |
| Discounts | Combined discounts are capped at 50% of cart total |
| Idempotency | Key derived from `userId + cartTotal + itemCount` |
| Returns | Only allowed on orders in `DELIVERED` status |
| Cancellation | Not allowed on already-cancelled, delivered, or failed orders |

---

## How to Run

### Prerequisites

| Tool | Version |
|------|---------|
| Java (JDK) | 17 or higher |
| Maven | 3.6 or higher |

### Build

```bash
mvn clean package
```

### Run

```bash
java -jar target/ecommerce-order-engine.jar
```

### Run via Maven (without building JAR)

```bash
mvn compile exec:java -Dexec.mainClass="com.project.ecommerce.Main"
```

### Run in Eclipse

1. **File → Import → Maven → Existing Maven Projects**
2. Browse to the project root folder → Finish
3. Open `Main.java` → Right-click → **Run As → Java Application**
4. Interact via the **Console** tab

---

## CLI Menu Reference

```
╔══════════════════ MAIN MENU ══════════════════╗
║  1.  Add Product          10. Low Stock Alert  ║
║  2.  View Products        11. Return Product   ║
║  3.  Add to Cart          12. Simulate Users   ║
║  4.  Remove from Cart     13. View Logs        ║
║  5.  View Cart            14. Failure Mode     ║
║  6.  Apply Coupon          0. Exit             ║
║  7.  Place Order                               ║
║  8.  Cancel Order                              ║
║  9.  View Orders                               ║
╚═══════════════════════════════════════════════╝
```

| Option | Task |
|--------|------|
| 1 — Add Product | Add a new product with ID, name, price, stock |
| 2 — View Products | List all products with stock/reserved/available counts |
| 3 — Add to Cart | Add item to a user's cart; reserves stock immediately |
| 4 — Remove from Cart | Remove item; releases reserved stock |
| 5 — View Cart | Show cart contents with live discount breakdown |
| 6 — Apply Coupon | Apply `SAVE10` or `FLAT200` coupon |
| 7 — Place Order | Convert cart to order atomically; triggers payment |
| 8 — Cancel Order | Cancel an eligible order and restore stock |
| 9 — View Orders | Browse all orders, search by ID, or filter by status |
| 10 — Low Stock Alert | Show products at or below threshold stock |
| 11 — Return Product | Partial return on a delivered order |
| 12 — Simulate Users | Concurrent thread simulation for a single product |
| 13 — View Logs | Audit log, event log, or flagged fraud users |
| 14 — Failure Mode | Toggle high-probability payment failure injection |

---

## Coupon Codes

| Code | Discount |
|------|----------|
| `SAVE10` | 10% off the cart total |
| `FLAT200` | ₹200 flat discount |

> Discounts stack with bulk and quantity discounts but are capped at **50% of the cart total**.

---

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Language | Java 17 |
| Build | Apache Maven 3.x |
| Concurrency | `java.util.concurrent` — `ReentrantLock`, `AtomicInteger`, `ExecutorService`, `CountDownLatch` |
| Data Storage | In-memory (`ConcurrentHashMap`) |
| Design Patterns | Singleton, State Machine, Observer (EventBus), Chain of Responsibility (Rollback) |
| Architecture | Layered (CLI → Service → Repository) + Microservice Simulation |

---

> **Hackathon Submission** · Distributed E-Commerce Order Engine · Java CLI · All 20 Tasks Implemented