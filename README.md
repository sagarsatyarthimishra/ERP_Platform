# 🚀 ERP Microservices Project

Enterprise Resource Planning (ERP) system built using **Spring Boot 3+, Java 21, PostgreSQL**, following a **Microservices Architecture** with secure inter-service communication, real-time chat, finance management, employee management, and project tracking.

---

# 🏗 Architecture Overview

## Tech Stack

* **Backend:** Spring Boot 3+, Java 21
* **Database:** PostgreSQL
* **Service Discovery:** Eureka Server
* **API Gateway:** Spring Cloud Gateway
* **Inter-service Communication:** OpenFeign
* **Authentication:** JWT-based security
* **Real-time Communication:** WebSocket (STOMP)
* **File Storage:** Supabase (S3 compatible)
* **Async Processing:** Spring @Async + Custom Executor
* **Containerization:** Docker

---

# 📦 Microservices Overview

```
auth-service
employee-service
finance-service
project-service
chat-service
client-service
lead-service
gateway-service
eureka-server
nginx
```

Each service is independently deployable and registered with Eureka.

---

# 🔐 Authentication & Security (auth-service)

## Features

* JWT-based login system
* Role-based access control (ROLE_ADMIN, ROLE_EMPLOYEE, etc.)
* Internal API key authentication (`X-Internal-Api-Key`)
* Password encoding using BCrypt
* Token validation in Gateway and Services

## Technical Working

1. User logs in → JWT token generated.
2. JWT contains:

   * `sub` (employeeId)
   * `roles`
   * expiration
3. Every request passes through:

   * `JwtAuthenticationFilter`
   * SecurityContext is populated
4. Services validate JWT independently.
5. Internal service-to-service calls use `X-Internal-Api-Key`.

---

# 👨‍💼 Employee Service

## Core Features

* Create / Update / Delete Employees
* Profile Image Upload (Supabase)
* CSV & Excel Import/Export
* Role assignment
* Login access control
* Notification system
* Auth-service integration
* Async email sending

## Technical Flow

### Employee Creation

1. Validate request.
2. Save employee in DB.
3. If loginAllowed = true:

   * Call auth-service `/internal/auth/register`
4. Upload profile image to Supabase.
5. Send welcome email (Async).

### Notifications

* Stored in `notification` table.
* Async method with `REQUIRES_NEW` transaction.
* Supports:

  * Single send
  * Bulk send
  * Mark as read
  * Clear all

---

# 💰 Finance Service

## Core Modules

* Invoice Management
* Payment Management
* Credit Notes
* Payment Gateways
* Auto-calculation engine

---

## 🧾 Invoice System

### Features

* Create Invoice
* Apply Discount (%)
* Apply Tax (%)
* Add Adjustment (+/-)
* Track Paid & Unpaid Amount
* Auto Status Update:

  * UNPAID
  * PAID
  * CREDIT_NOTES

### Technical Calculation Logic

`calculateAmounts()` method:

```
discountAmount = amount * discount / 100
taxAmount = (amount - discountAmount) * tax / 100
total = amount - discountAmount + taxAmount + adjustment
unpaidAmount = total - paidAmount
```

Status logic:

* If unpaidAmount == 0 → PAID
* If credit note applied → CREDIT_NOTES
* Else → UNPAID

Uses:

* @PrePersist
* @PreUpdate

---

## 💳 Payment System

### Features

* Record Payment
* Link to Invoice
* Link to Client & Project
* Payment Gateway mapping
* Receipt upload (Supabase)

### Technical Working

* Payment defaults to `COMPLETED`
* On payment creation:

  * Invoice.paidAmount updated
  * Invoice recalculates unpaidAmount
  * Status auto updated

---

## 📄 Credit Notes

### Features

* Create credit note per invoice
* Positive/negative adjustment
* Tax handling
* File attachment

### Technical Flow

* Stored in `credit_notes` table
* Linked via ManyToOne relationship
* Adjustment applied to invoice
* Invoice recalculates totals

---

# 📁 Project Service

## Features

* Create Projects
* Assign Employees
* Link Clients
* Project Budget Tracking
* Defensive enrichment

## Technical Working

* Uses OpenFeign to:

  * employee-service
  * client-service
* Uses fallbackFactory to prevent blocking.
* If external service fails:

  * Partial response returned
  * Core project data remains intact

---

# 💬 Chat Service (Real-time)

## Features

* WebSocket STOMP messaging
* Private chat rooms
* Message search
* Typing indicator
* Online status
* Read receipts
* File attachments
* Soft delete per user

---

## Technical Architecture

### WebSocket Flow

1. Client connects to `/ws-chat`
2. JWT validated during CONNECT
3. Principal set via AuthChannelInterceptor
4. Messages sent to:

   * `/app/chat`
5. Broker distributes to:

   * `/topic`
   * `/queue`
   * `/user`

---

### Message Lifecycle

1. Save message in DB.
2. Broadcast via WebSocketService.
3. Update status:

   * SENT
   * DELIVERED
   * READ
4. Trigger NotificationService.

---

### File Attachments

* Stored in Supabase S3.
* File metadata stored in DB.
* Public URL generated.

---

# 👥 Client Service

## Features

* Manage clients
* Used by finance & project services
* Internal secure API exposure

---

# 📈 Lead Service

## Features

* Lead creation
* Lead tracking
* Status update
* Conversion tracking

---

# 🌐 Gateway Service

## Responsibilities

* Route requests to services
* JWT validation
* Global filter support
* CORS handling
* Centralized entry point

---

# 📊 Database Design Principles

* Proper normalization
* ManyToOne & OneToMany mapping
* Lifecycle hooks
* Audit timestamps
* Defensive null handling
* ElementCollection for file lists

---

# 🔄 Inter-Service Communication

## Method Used

* Spring Cloud OpenFeign

## Security

* Internal API key header:

  ```
  X-Internal-Api-Key
  ```
* JWT forwarded where required.

---

# 📂 File Storage (Supabase S3)

## Used In

* Employee profile pictures
* Invoice attachments
* Payment receipts
* Chat file attachments

## Technical Flow

1. Create metadata entity.
2. Upload to bucket.
3. Generate public URL.
4. Save URL in DB.

---

# ⚙️ Async & Performance

* Custom ThreadPoolTaskExecutor
* SecurityContext propagation
* Non-blocking notification dispatch
* Defensive Feign fallback handling

---

# 🐳 Docker Setup

* Each service containerized
* docker-compose.yml included
* PostgreSQL container
* pgAdmin container
* Network isolated containers

---

# 📌 Key Design Principles

* Loose coupling
* High cohesion
* Fail-safe inter-service calls
* Defensive programming
* Clean layered architecture
* DTO separation from Entity
* Role-based security
* Centralized exception handling

---

# 🔮 Future Enhancements (Planned)

* Audit logging module
* Redis caching
* Distributed tracing
* Centralized logging (ELK)
* CI/CD pipeline
* Multi-tenant support
* Payment gateway integration (Razorpay/Stripe)
* Role-based UI control

---

# 🧠 Author

**Sagar Satyarthi Mishra**
Java Developer
