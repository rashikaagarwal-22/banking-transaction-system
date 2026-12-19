# Banking Transaction System

## About

SecureBank is a backend banking transaction system built with Spring Boot and PostgreSQL that supports concurrent deposits, withdrawals, transfers, auditing, and reporting. It pairs pessimistic row-level locking and idempotency checks with role-based access control and a lightweight static web interface.

## Features

- **Core Transactions:** Deposits, withdrawals, and transfers with positive-amount, active-account, and sufficient-balance validation.
- **Concurrency & Consistency:** `PESSIMISTIC_WRITE` (`SELECT ... FOR UPDATE`) locking, ascending account-ID lock ordering on transfers to prevent deadlocks, and `CHECK (balance >= 0)` database constraints.
- **Idempotency:** Duplicate `transactionId` rejection (`HTTP 409`) via repository lookup and a `UNIQUE` constraint on `transaction.transaction_id`.
- **Auditing & Failure Tracking:** Out-of-transaction `REQUIRES_NEW` audit logging (`transaction_audit`), categorized failed-transaction tracking (`failed_transaction`), and structured SLF4J file/console logs (`logs/transactions.log`).
- **Security & Ownership:** HTTP Basic authentication with `CUSTOMER` and `ADMIN` roles, account ownership checks on transactions, self-registration (`POST /api/auth/register`), and account opening (`POST /api/accounts/open`).
- **Web UI & API Docs:** Static dashboard pages (`index.html`, `register.html`, `customer.html`, `open-account.html`, `history.html`, `admin.html`) and interactive OpenAPI/Swagger UI.

## Tech Stack

- Java 17
- Spring Boot 4.2.0 (`spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, `spring-boot-starter-security`)
- Maven
- PostgreSQL 16
- springdoc-openapi (`3.2.1`)
- Logback (SLF4J)
- HTML, CSS, Vanilla JavaScript

## Prerequisites

- Java 17
- Maven
- PostgreSQL 16

## Setup

The Spring Boot project lives inside the `transactionsystem` folder. From the repository root:

1. Create the PostgreSQL database `banking_db`:
   ```bash
   createdb banking_db
   ```
2. Apply the schema:
   ```bash
   psql banking_db -f transactionsystem/db/schema.sql
   ```
3. Run the migration files in order if they are not already included in `schema.sql`:
   ```bash
   psql banking_db -f transactionsystem/db/migration_step7.sql
   psql banking_db -f transactionsystem/db/migration_step8.sql
   psql banking_db -f transactionsystem/db/migration_step10.sql
   ```
4. Seed initial customers and accounts:
   ```bash
   psql banking_db -f transactionsystem/db/seed.sql
   ```
5. Set the PostgreSQL username (and password if needed) in `transactionsystem/src/main/resources/application.properties`.
6. Start the application:
   ```bash
   cd transactionsystem
   mvn spring-boot:run
   ```

## Demo Accounts

On startup, `PasswordSeeder` sets `password123` (BCrypt-encoded) for any seeded customer whose password is `null`. **For local use only:**

| Role | Email | Password |
| --- | --- | --- |
| `ADMIN` | `alice.mercer@example.com` | `password123` |
| `CUSTOMER` | `bob.carter@example.com` | `password123` |
| `CUSTOMER` | `carol.diaz@example.com` | `password123` |
| `CUSTOMER` | `david.patel@example.com` | `password123` |

## Demo Steps

1. Open `http://localhost:8080/` and sign in with a customer account (or register at `http://localhost:8080/register.html`).
2. Perform **Deposit**, **Withdraw**, and **Transfer** operations on the customer dashboard, check history at `http://localhost:8080/history.html`, or open another account at `http://localhost:8080/open-account.html`.
3. Sign in as `alice.mercer@example.com` to view all accounts, audit logs, and failed transactions at `http://localhost:8080/admin.html`.
4. Explore the API in Swagger UI at `http://localhost:8080/swagger-ui.html`.

## How to Run Tests

From the repository root, change into `transactionsystem` before running Maven:

- Run all tests:
  ```bash
  cd transactionsystem
  mvn test
  ```
- Run the concurrency and idempotency tests:
  ```bash
  cd transactionsystem
  mvn test -Dtest=ConcurrencyTest
  ```
- Run the performance simulation with `50,000` operations per thread count:
  ```bash
  cd transactionsystem
  mvn test -Dtest=PerformanceSimulationTest#runComparison -Dperf.total=50000
  ```

## SQL Reports

PostgreSQL analytical queries (top 10 accounts by volume, failed transactions by category, daily totals by type, accounts with more than 5 transactions, and customer transaction history) are in [transactionsystem/db/reports.sql](transactionsystem/db/reports.sql):

```bash
psql banking_db -f transactionsystem/db/reports.sql
```

Report 2 (`failed-by-reason`) is also exposed via `GET /api/reports/failed-by-reason` for `ADMIN` users.

## Project Structure

```text
banking-transaction-system/
├── README.md
└── transactionsystem/
    ├── pom.xml
    ├── db/
    │   ├── schema.sql
    │   ├── migration_step7.sql
    │   ├── migration_step8.sql
    │   ├── migration_step10.sql
    │   ├── seed.sql
    │   └── reports.sql
    ├── docs/
    │   ├── architecture.md
    │   ├── design-note.md
    │   ├── er-diagram.png
    │   ├── performance-analysis.md
    │   ├── performance-results.md
    │   ├── query-analysis.md
    │   ├── sample-logs.txt
    │   └── swagger.png
    └── src/
        ├── main/
        │   ├── java/com/bank/transactionsystem/
        │   │   ├── TransactionsystemApplication.java
        │   │   ├── config/        # SecurityConfig, OpenApiConfig, PasswordSeeder
        │   │   ├── controller/    # Transaction, Auth, Account, Audit, FailedTransaction, Report, Health
        │   │   ├── dto/           # DepositRequest, TransferRequest, RegisterRequest
        │   │   ├── entity/        # Customer, Account, TransactionRecord, TransactionAudit, FailedTransaction
        │   │   ├── exception/     # Custom exceptions & GlobalExceptionHandler
        │   │   ├── repository/    # JPA repositories with pessimistic locking & queries
        │   │   └── service/       # TransactionService, TransactionWorker, AuditService, TransactionLogger, CustomerUserDetailsService
        │   └── resources/
        │       ├── application.properties
        │       ├── logback-spring.xml
        │       └── static/        # index.html, register.html, customer.html, open-account.html, history.html, admin.html, app.js, style.css
        └── test/
            ├── java/com/bank/transactionsystem/
            │   ├── ConcurrencyTest.java
            │   ├── PerformanceSimulationTest.java
            │   └── TransactionsystemApplicationTests.java
            └── resources/
                └── application-perf.properties
```

## Documentation Links

- [Architecture](transactionsystem/docs/architecture.md)
- [Design Note](transactionsystem/docs/design-note.md)
- [ER Diagram](transactionsystem/docs/er-diagram.png)
- [Performance Analysis](transactionsystem/docs/performance-analysis.md)
- [Performance Results](transactionsystem/docs/performance-results.md)
- [Query Analysis](transactionsystem/docs/query-analysis.md)
- [Sample Logs](transactionsystem/docs/sample-logs.txt)
- [Swagger UI Screenshot](transactionsystem/docs/swagger.png)

## Security Notes

HTTP Basic authentication and the demo password (`password123`) are for local demonstration only. A production system would use token-based authentication (such as OAuth 2.0 / JWT) over HTTPS with externalized secrets.
