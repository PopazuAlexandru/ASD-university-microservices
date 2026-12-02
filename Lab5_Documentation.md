# Lab 5: Enterprise Integration Patterns & Microservices (Complete Solution)

---

# Part 1: Enterprise Integration Patterns (EIP) Workshop

## T1. Main Integration Challenges & Pattern Mapping Matrix (R1 – R15)

### Main Integration Challenges
1. **Syntactic & Protocol Heterogeneity:** 13 internal and external systems use incompatible data formats (two different JSON schemas, XML, legacy CSV, and large binary attachments) without allowing internal code modifications.
2. **Stateful Orchestration & Compensating Transactions:** Order processing involves conditional routing (fraud checks), asynchronous multi-warehouse inventory aggregation, payment authorization, and rollback compensation (releasing reserved inventory if payment fails).
3. **Reliability, Ordering & Data Privacy:** Messages must survive infrastructure restarts without loss, financial updates must reach the Accounting System in strict sequence, and personal identifiable information (PII) must be stripped before reaching the Analytics System.

### Requirements to Integration Patterns Table

| Requirement no | Integration pattern(s) | Justification |
| :--- | :--- | :--- |
| **R1. Order reception** | **Channel Adapter**<br>**Normalizer**<br>**Canonical Data Model**<br>**Datatype Channel** | `Channel Adapters` connect the Web Shop and Mobile App without modifying them. Because they emit different JSON schemas for equivalent order data, a `Normalizer` (combining `Content-Based Router` + `Message Translator`) transforms both formats into a single `Canonical Data Model` (CDM) and publishes them onto a dedicated `Datatype Channel`, decoupling downstream components from the order origin. |
| **R2. Order validation** | **Message Filter** (Validator)<br>**Invalid Message Channel** | A validation filter inspects every canonical order for mandatory fields, data types, and business constraints. Valid orders proceed to enrichment, whereas malformed orders are routed to an `Invalid Message Channel` for investigation without blocking valid traffic. |
| **R3. Customer information** | **Content Enricher**<br>**Request-Reply**<br>**Correlation Identifier**<br>**Channel Adapter** | Incoming orders contain only `customerId`. A `Content Enricher` queries the CRM (via a `Channel Adapter`) using `Request-Reply` and `Correlation Identifier`, retrieves the delivery address, customer tier, and loyalty discounts, and appends them to the order message. |
| **R4. Product distribution** | **Splitter**<br>**Content-Based Router**<br>**Correlation Identifier**<br>**Message Sequence** | A `Splitter` breaks a multi-item order into individual line-item messages tagged with a shared `Correlation Identifier` (`orderId`) and `Message Sequence` metadata (`position/total`). A `Content-Based Router` then routes each item strictly to the warehouse responsible for its product category. |
| **R5. Warehouse communication** | **Channel Adapter**<br>**Canonical Data Model**<br>**Format Indicator** | Each warehouse uses a distinct format (WMS A: XML, WMS B: JSON, WMS C: CSV). Dedicated `Channel Adapters` (with embedded translators and `Format Indicator`) convert messages between the `Canonical Data Model` and each WMS's native format, shielding warehouses from external schemas. |
| **R6. Inventory confirmation** | **Aggregator**<br>**Composed Message Processor**<br>**Correlation Identifier**<br>**Message Sequence**<br>**Message Expiration**<br>**Dead Letter Channel** | Working with `Splitter` and `Router` as a `Composed Message Processor`, an `Aggregator` correlates asynchronous warehouse replies using `Correlation Identifier` and `Message Sequence` to produce a consolidated inventory status. `Message Expiration` detects unresponsive warehouses and routes timed-out orders to a `Dead Letter Channel` / investigation queue. |
| **R7. Fraud detection** | **Content-Based Router**<br>**Request-Reply**<br>**Correlation Identifier** | A `Content-Based Router` inspects order value (`> 1,000 EUR`), region risk, and customer suspicion flags. High-risk orders are sent via `Request-Reply` (with `Correlation Identifier`) to the `Fraud Detection System`; standard orders bypass fraud verification. |
| **R8. Payment processing** | **Process Manager**<br>**Command Message**<br>**Request-Reply**<br>**Correlation Identifier** | A stateful `Process Manager` tracks order workflow state. Once inventory and fraud checks pass, it sends an `AuthorizePayment` `Command Message` via `Request-Reply` to the `Payment Service`. If payment fails, the `Process Manager` issues compensating `ReleaseInventory` `Command Messages` to the warehouses. |
| **R9. Shipping quotation** | **Scatter-Gather**<br>**Recipient List**<br>**Aggregator**<br>**Request-Reply**<br>**Return Address**<br>**Message Expiration** | `Scatter-Gather` broadcasts a quote request (including `Return Address` and `Correlation Identifier`) to all three shipping providers (`Recipient List`) and collects responses via an `Aggregator` bounded by `Message Expiration`, selecting the optimal carrier based on cost and delivery time. |
| **R10. Order notifications** | **Publish-Subscribe Channel**<br>**Event Message**<br>**Message Bus** | Upon order confirmation, an `OrderConfirmed` `Event Message` is published to a `Publish-Subscribe Channel` on the `Message Bus`. `Accounting`, `Notification`, and `Analytics` subscribe independently, allowing future consumers to be added without changing the order workflow. |
| **R11. Data privacy** | **Content Filter** | Before events reach the `Analytics System`, a `Content Filter` strips sensitive and unnecessary fields (customer name, delivery address, payment details), forwarding only anonymized sales metrics. |
| **R12. Document management** | **Claim Check** | Large invoices and shipping documents are stored once in the `Document Management System`, which returns a lightweight `claimCheckId`. Messages carry only this reference ID, and downstream services fetch full documents only when needed. |
| **R13. Communication reliability** | **Guaranteed Delivery**<br>**Point-to-Point Channel**<br>**Dead Letter Channel** | `Guaranteed Delivery` persists messages on disk across durable `Point-to-Point Channels`, surviving broker restarts and buffering messages during application outages. Messages exceeding retry limits are moved to a `Dead Letter Channel`. |
| **R14. Message ordering** | **Resequencer**<br>**Message Sequence**<br>**Correlation Identifier** | Financial updates carry `orderId` (`Correlation Identifier`) and a monotonic sequence number (`Message Sequence`). A `Resequencer` placed before the `Accounting System` buffers out-of-order updates and delivers them strictly in sequence (`1, 2, 3...`). |
| **R15. System evolution** | **Canonical Data Model**<br>**Message Bus**<br>**Channel Adapter**<br>**Messaging Bridge**<br>**Dynamic Router** | Using a `Canonical Data Model` and `Message Bus` limits integration coupling to `O(N)` adapters. Onboarding new warehouses or carriers only requires adding a `Channel Adapter` (or `Messaging Bridge` for foreign brokers) and updating `Dynamic Router` / `Publish-Subscribe` rules. |

---

## T2. Integration Architecture Diagram

```mermaid
%%{init: {'theme': 'dark'}}%%
flowchart TB
    subgraph ChannelsIn["1. Order Ingestion & Normalization"]
        WebShop["1. Web Shop (JSON)"]
        MobileApp["2. Mobile App (JSON v2)"]
        AdpWeb["Channel Adapter"]
        AdpMob["Channel Adapter"]
        Norm["Normalizer<br/>(Canonical Data Model)"]
        OrderChan[["Datatype Channel:<br/>Canonical Orders (Guaranteed Delivery)"]]
    end

    subgraph ValidationEnrich["2. Validation & Enrichment"]
        Validator["Message Filter<br/>(Order Validator)"]
        InvChan[["Invalid Message Channel"]]
        Enricher["Content Enricher"]
        CRM["3. CRM System"]
    end

    subgraph Orchestration["3. Stateful Workflow (Process Manager)"]
        PM["Process Manager<br/>(Order State Machine)"]
        DLQ[["Dead Letter Channel<br/>(Timeouts & Undelivered)"]]
    end

    subgraph WarehouseFlow["4. Composed Message Processor (Inventory)"]
        Splitter["Splitter<br/>(Correlation ID + Seq)"]
        CBR_Wh["Content-Based Router"]
        AdpWhA["Adapter (XML)"]
        AdpWhB["Adapter (JSON)"]
        AdpWhC["Adapter (CSV)"]
        WhA["4. WMS A (Electronics)"]
        WhB["5. WMS B (Clothing)"]
        WhC["6. WMS C (Household)"]
        AggWh["Aggregator<br/>(Message Expiration Timeout)"]
    end

    subgraph FraudPayShip["5. Fraud, Payment & Shipping"]
        CBR_Fraud["Content-Based Router<br/>(>1000 EUR / High Risk)"]
        FraudSys["8. Fraud Detection System"]
        PaySys["7. Payment Service"]
        SG_Ship["Scatter-Gather<br/>(Recipient List + Aggregator)"]
        Ship1["10a. Shipping Provider 1"]
        Ship2["10b. Shipping Provider 2"]
        Ship3["10c. Shipping Provider 3"]
    end

    subgraph PubSubOut["6. Enterprise Message Bus & Downstream Consumers"]
        DMS["13. Document Mgmt System<br/>(Claim Check Store)"]
        PubSub[["Publish-Subscribe Channel<br/>(OrderConfirmed Event)"]]
        Reseq["Resequencer<br/>(Message Sequence)"]
        AccSys["9. Accounting System"]
        NotifSys["11. Notification System"]
        CFilter["Content Filter<br/>(Remove PII / Payment)"]
        AnaSys["12. Analytics System"]
    end

    WebShop --> AdpWeb --> Norm
    MobileApp --> AdpMob --> Norm
    Norm --> OrderChan --> Validator

    Validator -->|Invalid| InvChan
    Validator -->|Valid| Enricher
    Enricher <-->|Request-Reply| CRM
    Enricher --> PM

    PM -->|Command: Check/Reserve| Splitter
    Splitter --> CBR_Wh
    CBR_Wh --> AdpWhA <--> WhA
    CBR_Wh --> AdpWhB <--> WhB
    CBR_Wh --> AdpWhC <--> WhC
    WhA & WhB & WhC --> AggWh
    AggWh -->|Timeout| DLQ
    AggWh -->|Consolidated Stock| PM

    PM --> CBR_Fraud
    CBR_Fraud -->|High Risk| FraudSys
    FraudSys -->|Verified| PM
    CBR_Fraud -->|Low Risk| PM

    PM <-->|Command: Authorize / Compensate| PaySys
    PM <-->|Request Quotes| SG_Ship
    SG_Ship <--> Ship1 & Ship2 & Ship3

    PM <-->|Store PDFs -> Claim Check ID| DMS
    PM -->|Publish Event| PubSub

    PubSub --> Reseq --> AccSys
    PubSub --> NotifSys
    PubSub --> CFilter --> AnaSys
    AccSys & NotifSys & AnaSys -.->|Delivery Failure| DLQ
```

---

## T3. Processing of Operational Scenarios

1. **Successful order containing products from all three warehouses:**
   * The order enters via its `Channel Adapter`, is converted into the `Canonical Data Model` by the `Normalizer`, passes `Message Filter` validation, and is enriched with customer address and loyalty tier by the `Content Enricher` (querying `CRM`).
   * The `Process Manager` dispatches the order to the `Splitter` (tagging items with a shared `Correlation Identifier` and `Message Sequence` 1/3, 2/3, 3/3), and the `Content-Based Router` forwards each item to WMS A (XML), WMS B (JSON), and WMS C (CSV) via their format adapters.
   * The `Aggregator` collects all three confirmations, notifies the `Process Manager`, bypasses `Fraud Detection` (if under 1,000 EUR and low risk), authorizes payment via `Payment Service`, collects shipping quotes via `Scatter-Gather`, stores PDFs in `DMS` (attaching a `Claim Check` ID), and publishes `OrderConfirmed` to the `Publish-Subscribe Channel`. `Accounting` (via `Resequencer`), `Notification`, and `Analytics` (via `Content Filter`) consume the event independently.
2. **Order requiring additional fraud verification:**
   * Once the `Aggregator` confirms inventory availability, the `Process Manager` routes the order to the fraud `Content-Based Router`.
   * Because the total exceeds EUR 1,000 (or originates from a high-risk region / suspicious customer), the router sends a `Request-Reply` message (with `Correlation Identifier`) to the `Fraud Detection System` and suspends the workflow until a decision arrives.
   * If approved, payment processing proceeds; if flagged as fraudulent, the `Process Manager` cancels the order and issues compensating `ReleaseInventory` `Command Messages` to the warehouses.
3. **Order for which one warehouse does not respond:**
   * When the `Splitter` dispatches item requests, the `Aggregator` starts a timer based on `Message Expiration`.
   * Two warehouses reply, while the third remains unresponsive past the deadline.
   * The `Aggregator` closes the correlation group as timed out, notifies the `Process Manager`, routes the order to the `Dead Letter Channel` / manual investigation queue, and issues compensating `ReleaseInventory` commands to the two responsive warehouses.
4. **Order for which payment authorization fails:**
   * Inventory has already been reserved across the warehouses, and the `Process Manager` sends an `AuthorizePayment` `Command Message` to the `Payment Service`.
   * The `Payment Service` returns a declined/failed reply.
   * Using its stored workflow state, the `Process Manager` executes a compensating transaction: it sends `ReleaseInventory` `Command Messages` to each involved warehouse adapter to undo the stock reservation and notifies the `Notification System` to alert the customer.
5. **Order containing invalid information:**
   * Immediately after normalization, the canonical order is inspected by the `Message Filter` (Order Validator) before reaching the CRM or warehouses.
   * Missing mandatory fields or invalid data types trigger immediate diversion to the `Invalid Message Channel`.
   * The invalid order is isolated for operator inspection without disrupting valid orders or consuming downstream resources.

---
---

# Part 2: Lab 5 Microservices (All 4 Services Implemented)

## 1. Microservices Architecture & Synchronous REST APIs

```mermaid
%%{init: {'theme': 'dark'}}%%
flowchart TB
    Client["Postman / API Client"]

    subgraph Microservices["Spring Boot Microservices (Synchronous REST)"]
        StudentSvc["1. Student Management Service<br/>(Port 8081)"]
        ProfSvc["2. Professor Management Service<br/>(Port 8082)"]
        CourseSvc["3. Course Management Service<br/>(Port 8083)"]
        GradingSvc["4. Grading Service<br/>(Port 8084)"]
    end

    subgraph Databases["Database per Service (H2 In-Memory)"]
        StudentDB[("student_db")]
        ProfDB[("professor_db")]
        CourseDB[("course_db")]
        GradingDB[("grading_db")]
    end

    Client -->|REST / JSON| StudentSvc
    Client -->|REST / JSON| ProfSvc
    Client -->|REST / JSON| CourseSvc
    Client -->|REST / JSON| GradingSvc

    StudentSvc --> StudentDB
    ProfSvc --> ProfDB
    CourseSvc --> CourseDB
    GradingSvc --> GradingDB

    StudentSvc -->|GET /api/courses/{id}<br/>(Validate Registration)| CourseSvc
    StudentSvc -->|GET /api/grades/student/{id}<br/>(Retrieve Grades)| GradingSvc
    ProfSvc -->|GET /api/courses/{id}<br/>(Validate Assignment)| CourseSvc
    GradingSvc -->|GET /api/students/{id}<br/>(Validate Student)| StudentSvc
    GradingSvc -->|GET /api/courses/{id}<br/>(Validate Course)| CourseSvc
```

### Implemented Microservices & Pre-seeded Demo Data (`ID = 1`)

1. **`student-service` (Port `8081` | DB: `student_db`)**
   * Pre-seeded record: `id=1`, `George Alexandru Popazu`, group `1241 EC`.
   * Endpoints: `POST /api/students`, `GET /api/students`, `GET /api/students/{id}`, `PUT /api/students/{id}`, `POST /api/students/{id}/registrations` (calls `course-service`), `GET /api/students/{id}/registrations`, `GET /api/students/{id}/grades` (calls `grading-service`).
2. **`professor-service` (Port `8082` | DB: `professor_db`)**
   * Pre-seeded record: `id=1`, `Dr. Elena Ionescu`, department `Computer Science`.
   * Endpoints: `POST /api/professors`, `GET /api/professors`, `GET /api/professors/{id}`, `PUT /api/professors/{id}`, `GET /api/professors/{id}/assignments`, `PUT /api/professors/{id}/assignments` (calls `course-service`).
3. **`course-service` (Port `8083` | DB: `course_db`)**
   * Pre-seeded record: `id=1`, `CS-401 - Software Design and Architecture`.
   * Endpoints: `POST /api/courses`, `GET /api/courses`, `GET /api/courses/{id}`, `PUT /api/courses/{id}`, `DELETE /api/courses/{id}`.
4. **`grading-service` (Port `8084` | DB: `grading_db`)**
   * Endpoints: `POST /api/grades` (validates `studentId` against `student-service` and `courseId` against `course-service`), `PUT /api/grades/{gradeId}`, `GET /api/grades/student/{studentId}`, `GET /api/grades/course/{courseId}`.

---

## 2. How to Run & Test Everything

1. **Start all 4 microservices at once:**
   * Double-click **`start-all.bat`** (on Windows), OR open 4 terminals and run `mvn spring-boot:run` inside `course-service`, `student-service`, `professor-service`, and `grading-service`.
2. **Test in Postman:**
   * Import **`University_Microservices.postman_collection.json`** into Postman.
   * Run the requests inside **`0. End-to-End Synchronous Flow`** or test individual microservice folders (`8081`, `8082`, `8083`, `8084`).

---

## 3. Architecture Evaluation & Microservice Patterns

* **Advantages:** Independent scaling (e.g., scaling `grading-service` during exam periods), polyglot persistence readiness, and autonomous team development.
* **Disadvantages & Potential Pitfalls:**
  1. **Temporal Coupling & Cascading Failures:** Because communication is synchronous REST, if `grading-service` or `course-service` is down, dependent endpoints in `student-service` or `professor-service` fail.
  2. **No Cross-Database Foreign Keys:** Referential integrity must be enforced at the application layer via REST checks or eventual consistency.
  3. **Hardcoded URLs & Missing Auth:** Ports `8081`–`8084` are configured in `application.properties` and security is omitted per lab requirements.
* **Microservice Patterns Applicable:** `Database per Service`, `API Gateway` (with JWT Access Tokens), `API Composition`, `Circuit Breaker`, `Service Registry & Discovery`, `Command-Side Replica / Domain Events`, `Distributed Tracing (Correlation ID)`, and `Independent CI/CD Pipelines`.
