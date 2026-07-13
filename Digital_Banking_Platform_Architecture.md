# Digital Banking Platform - Microservices Architecture

## 1. High Level Architecture

### Vision
A modular digital banking platform composed of independently deployable services, each owning its own PostgreSQL database and domain logic. The architecture is optimized for scalability, security, resilience, and clear business ownership.

### Core Design Principles
- Domain-driven service boundaries
- Database-per-service
- API-first integration through Spring Cloud Gateway
- Secure identity and authorization through JWT
- Observability and auditability by design
- Event-driven notifications and fraud alerts where appropriate

### Logical Architecture
```mermaid
flowchart LR
    Client[Mobile / Web / Branch Portal] --> GW[Spring Cloud Gateway]
    GW --> Auth[Auth Service]
    GW --> KYC[KYC / Onboarding Service]
    GW --> Cust[Customer Service]
    GW --> Acct[Account Service]
    GW --> Transfer[Transfer Service]
    GW --> Txn[Transaction History Service]
    GW --> Fraud[Fraud Detection Service]
    GW --> Audit[Audit Service]
    GW --> Notify[Notification Service]

    Auth --> DB1[(Auth DB)]
    KYC --> DB2[(KYC DB)]
    Cust --> DB3[(Customer DB)]
    Acct --> DB4[(Account DB)]
    Transfer --> DB5[(Transfer DB)]
    Txn --> DB6[(Transaction DB)]
    Fraud --> DB7[(Fraud DB)]
    Audit --> DB8[(Audit DB)]
    Notify --> DB9[(Notification DB)]

    Eureka[Service Discovery - Eureka] --> Auth
    Eureka --> KYC
    Eureka --> Cust
    Eureka --> Acct
    Eureka --> Transfer
    Eureka --> Txn
    Eureka --> Fraud
    Eureka --> Audit
    Eureka --> Notify
```

### Runtime View
- Clients access the platform through Spring Cloud Gateway.
- Gateway performs routing, authentication, rate limiting, and request tracing.
- Eureka provides service registration and discovery.
- Each service exposes REST APIs via Spring Boot 3 and Spring Security.
- PostgreSQL is used independently per service.
- Swagger is used for API documentation and testing.

---

## 2. Service Boundaries

| Service | Primary Responsibility | Owns Data | Main Consumers |
|---|---|---|---|
| Auth Service | User authentication, JWT issuance, password handling, session lifecycle | Users, roles, credentials metadata | Gateway, all protected services |
| KYC / Onboarding Service | Customer onboarding, document intake, KYC review, approval workflow | KYC applications, verification outcomes | Customer Service, Compliance teams |
| Customer Service | Customer profile, personal data, contact info, customer status | Customer master data | Account Service, Transfer Service |
| Account Service | Accounts, balances, account lifecycle, limits, account status | Accounts, balance snapshots, account events | Transfer Service, Transaction Service |
| Transfer Service | Fund transfer orchestration, validation, settlement initiation | Transfer requests, statuses | Client apps, Account Service |
| Transaction History Service | Transaction retrieval, ledger views, reporting summaries | Transaction records, statement aggregates | Customer portal, support team |
| Fraud Detection Service | Rule evaluation, anomaly detection, alert creation | Fraud rules, alerts, risk scores | Transfer Service, Account Service |
| Audit Service | Immutable audit trail for business and security events | Audit events | All services |
| Notification Service | Email/SMS/push notifications for alerts, approvals, and confirmations | Notification templates, delivery records | Transfer Service, KYC Service, Fraud Service |

### Service Ownership Principles
- The service that creates or changes a business entity owns that entity’s state.
- Other services may read data, but should not directly mutate another service’s database.
- Cross-service consistency is handled via API calls or asynchronous events.

---

## 3. Database Per Service

Each service owns an isolated PostgreSQL schema/database. This avoids tight coupling and allows independent scaling.

| Service | Logical Database Schema | Key Tables |
|---|---|---|
| Auth Service | auth_db | users, roles, refresh_tokens, login_audit |
| KYC Service | kyc_db | kyc_applications, document_verifications, verification_decisions |
| Customer Service | customer_db | customers, addresses, contacts, customer_status_history |
| Account Service | account_db | accounts, account_limits, balance_history, account_events |
| Transfer Service | transfer_db | transfers, transfer_attempts, transfer_reversals |
| Transaction Service | transaction_db | transactions, posting_entries, statement_summaries |
| Fraud Service | fraud_db | fraud_rules, fraud_alerts, risk_scores |
| Audit Service | audit_db | audit_logs, audit_event_types |
| Notification Service | notification_db | notifications, templates, delivery_status |

### Data Ownership Model
- Customer profile data lives in Customer Service.
- Account balances live in Account Service.
- Transaction records live in Transaction Service.
- Auth secrets and identity data live in Auth Service.
- Audit logs are append-only and owned by Audit Service.

---

## 4. ER Diagrams

### Core Banking Domain ER
```mermaid
erDiagram
    CUSTOMER ||--o{ ACCOUNT : owns
    CUSTOMER ||--o{ KYC_APPLICATION : submits
    CUSTOMER ||--o{ FRAUD_ALERT : triggers
    ACCOUNT ||--o{ TRANSACTION : debits
    ACCOUNT ||--o{ TRANSACTION : credits
    TRANSFER ||--o{ TRANSACTION : generates
    CUSTOMER ||--o{ AUDIT_LOG : performs

    CUSTOMER {
        uuid customer_id PK
        string customer_number
        string status
        string full_name
        string email
        string phone
        datetime created_at
    }

    KYC_APPLICATION {
        uuid application_id PK
        uuid customer_id FK
        string document_type
        string verification_status
        datetime submitted_at
        datetime reviewed_at
    }

    ACCOUNT {
        uuid account_id PK
        uuid customer_id FK
        string account_number
        string account_type
        decimal balance
        string status
        datetime opened_at
    }

    TRANSFER {
        uuid transfer_id PK
        uuid source_account_id FK
        uuid destination_account_id FK
        decimal amount
        string currency
        string status
        datetime initiated_at
    }

    TRANSACTION {
        uuid transaction_id PK
        uuid source_account_id FK
        uuid destination_account_id FK
        uuid transfer_id FK
        decimal amount
        string type
        string status
        datetime posted_at
    }

    FRAUD_ALERT {
        uuid alert_id PK
        uuid customer_id FK
        string rule_name
        string severity
        string status
        datetime created_at
    }

    AUDIT_LOG {
        uuid audit_id PK
        uuid actor_id FK
        string target_type
        string action
        string result
        datetime created_at
    }
```

---

## 5. Service Communication Diagram

```mermaid
flowchart TD
    Client[Client App] --> Gateway[API Gateway]
    Gateway --> Auth[Auth Service]
    Gateway --> KYC[KYC Service]
    Gateway --> Customer[Customer Service]
    Gateway --> Account[Account Service]
    Gateway --> Transfer[Transfer Service]
    Gateway --> Txn[Transaction Service]
    Gateway --> Fraud[Fraud Service]
    Gateway --> Audit[Audit Service]
    Gateway --> Notify[Notification Service]

    Transfer --> Account
    Transfer --> Fraud
    Transfer --> Txn
    Transfer --> Audit
    Transfer --> Notify

    KYC --> Customer
    Account --> Customer
    Fraud --> Audit
    Customer --> Audit
    KYC --> Audit
```

### Communication Pattern
- Synchronous calls for simple request-response interactions like customer lookup and account validation.
- Asynchronous notifications for fraud alerts, audit events, and confirmations.
- All external traffic goes through the gateway, and service-to-service traffic uses secured internal endpoints.

---

## 6. API Contracts

### 1) Authentication
- POST /auth/login
  - Request: email, password
  - Response: accessToken, refreshToken, expiresAt
- POST /auth/refresh
  - Request: refreshToken
  - Response: accessToken

### 2) KYC / Customer Onboarding
- POST /kyc/applications
  - Request: customerId, documentType, documentNumber, documentFileReference
  - Response: applicationId, status
- GET /kyc/applications/{applicationId}
  - Response: application details and verification state
- PATCH /kyc/applications/{applicationId}/review
  - Request: reviewerId, decision, comments

### 3) Customer Management
- POST /customers
  - Request: profile details, contact details
  - Response: customerId
- GET /customers/{customerId}
  - Response: customer profile
- PATCH /customers/{customerId}
  - Request: updated profile fields

### 4) Account Management
- POST /accounts
  - Request: customerId, accountType, currency
  - Response: accountId, accountNumber
- GET /accounts/{accountId}
  - Response: account details and current status
- PATCH /accounts/{accountId}/status
  - Request: status, reason

### 5) Fund Transfer
- POST /transfers
  - Request: sourceAccountId, destinationAccountId, amount, currency, description
  - Response: transferId, status
- GET /transfers/{transferId}
  - Response: transfer status and details

### 6) Transaction History
- GET /customers/{customerId}/transactions
  - Query params: fromDate, toDate, page, size
  - Response: list of transactions with pagination

### 7) Fraud Alerts
- GET /fraud/alerts/{customerId}
  - Response: active and historical alerts
- POST /fraud/events
  - Request: eventType, customerId, accountId, metadata

### 8) Audit Logging
- POST /audit/events
  - Request: actorId, targetType, action, result, metadata

### API Design Guidelines
- Use REST over HTTPS.
- Use consistent naming: nouns, plural resources, versioned endpoints where needed.
- Use standard HTTP status codes.
- Protect all business APIs with JWT-based authorization.
- Document all endpoints with Swagger.

---

## 7. Package Structures

A recommended Spring Boot package structure for each service:

```text
com.bank.<service-name>
├── application
│   ├── dto
│   ├── mapper
│   ├── service
│   └── usecase
├── domain
│   ├── model
│   ├── exception
│   └── port
├── adapter
│   ├── inbound
│   │   └── rest
│   └── outbound
│       ├── persistence
│       └── integration
├── infrastructure
│   ├── config
│   ├── security
│   ├── validation
│   └── swagger
└── Bootstrap.java
```

### Suggested Service-Level Package Layout
- Auth Service: security, token, password reset, role management
- KYC Service: application review workflow, document verification
- Customer Service: profile management, contact management
- Account Service: account lifecycle, ledger operations, balance management
- Transfer Service: orchestration, validation, payment state machine
- Transaction Service: postings, query, reporting
- Fraud Service: scoring engine, rule engine, alert management
- Audit Service: append-only event sink, query APIs
- Notification Service: templates, delivery adapters

---

## 8. Sequence Flows

### A. Customer Onboarding Flow
```mermaid
sequenceDiagram
    participant C as Client
    participant G as Gateway
    participant K as KYC Service
    participant CU as Customer Service
    participant A as Account Service
    participant AU as Audit Service

    C->>G: Submit onboarding request
    G->>K: Create KYC application
    K->>CU: Create customer profile
    CU-->>K: Customer created
    K->>A: Create initial account(s)
    A-->>K: Account created
    K->>AU: Log onboarding events
    K-->>C: Application submitted / pending review
```

### B. Fund Transfer Flow
```mermaid
sequenceDiagram
    participant C as Client
    participant G as Gateway
    participant T as Transfer Service
    participant A as Account Service
    participant TX as Transaction Service
    participant F as Fraud Service
    participant AU as Audit Service

    C->>G: Initiate transfer request
    G->>T: Create transfer
    T->>A: Validate source/destination accounts
    A-->>T: Validation success
    T->>F: Evaluate transaction risk
    F-->>T: Risk score / allow or block
    T->>TX: Post transaction
    TX-->>T: Transaction recorded
    T->>AU: Log transfer event
    T-->>C: Transfer accepted or pending
```

### C. Fraud Alert Flow
```mermaid
sequenceDiagram
    participant T as Transfer Service
    participant F as Fraud Service
    participant N as Notification Service
    participant AU as Audit Service

    T->>F: Send transaction event
    F->>F: Evaluate rule engine
    F->>N: Trigger fraud alert notification
    F->>AU: Record fraud alert event
```

---

## 9. Security Design

### Authentication and Authorization
- The Auth Service issues JWT access tokens and refresh tokens.
- All business services validate JWTs using Spring Security.
- Role-based access control (RBAC) is enforced per endpoint.
- Sensitive operations require stronger privileges such as admin or support roles.

### Security Controls
- HTTPS for all external communication.
- Gateway-based authentication and routing.
- Input validation and DTO-level constraints.
- Password hashing with strong algorithms in Auth Service.
- Token expiry and refresh token rotation.
- Rate limiting at the gateway level.
- Secrets stored in environment variables or vault-based configuration.
- Audit logging for all privileged actions.

### Recommended Security Layers
1. API Gateway
   - Authentication filter
   - Rate limiting
   - Request validation
2. Service Layer
   - Method-level authorization
   - Business validation
3. Data Layer
   - Database-level access controls
   - Encryption at rest for sensitive fields
4. Observability & Compliance
   - Audit trails
   - Alerting for suspicious activity

### Compliance Considerations
- KYC data must be stored and accessed with strict access control.
- Audit logs should be immutable and tamper-evident.
- Customer financial data must be encrypted and protected by least-privilege access.

---

## Summary
This design provides a scalable, secure, and business-aligned microservices architecture for a digital banking platform. It satisfies the required domains of onboarding, customer management, account handling, fund transfers, transaction history, fraud monitoring, audit capabilities, and secure authentication.
