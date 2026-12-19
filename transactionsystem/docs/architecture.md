# System Architecture

```mermaid
flowchart TD
    UI["Browser Pages (index.html, register.html, customer.html, open-account.html, history.html, admin.html, app.js, style.css)"]
    SEC["SecurityConfig + CustomerUserDetailsService (HTTP Basic Auth and Role Rules)"]

    subgraph Controllers["Controllers & Exception Handling"]
        TC["TransactionController"]
        AUTHC["AuthController"]
        AC["AccountController"]
        AUDC["AuditController"]
        FC["FailedTransactionController"]
        RC["ReportController"]
        HC["HealthController"]
    end

    TS["TransactionService (Timing, AuditService, TransactionLogger)"]
    AS["AuditService (REQUIRES_NEW Audit & Failure Records)"]
    TL["TransactionLogger (Structured SLF4J Logs)"]
    TW["TransactionWorker (@Transactional, Ownership Check, Pessimistic Locks)"]

    subgraph Repositories["Repositories & JDBC"]
        AR["AccountRepository"]
        CR["CustomerRepository"]
        TR["TransactionRepository"]
        AUDR["AuditRepository"]
        FR["FailedTransactionRepository"]
        JDBC["JdbcTemplate"]
    end

    DB["PostgreSQL (banking_db)"]

    UI --> SEC
    SEC --> TC
    SEC --> AUTHC
    SEC --> AC
    SEC --> AUDC
    SEC --> FC
    SEC --> RC
    SEC --> HC

    TC --> TS
    TC --> TR
    TC --> AR
    TC --> CR
    AUTHC --> CR
    AUTHC --> AR
    AC --> AR
    AC --> CR
    AUDC --> AUDR
    FC --> FR
    RC --> JDBC

    TS --> TW
    TS --> AS
    TS --> TL
    AS --> AUDR
    AS --> FR

    TW --> AR
    TW --> CR
    TW --> TR

    AR --> DB
    CR --> DB
    TR --> DB
    AUDR --> DB
    FR --> DB
    JDBC --> DB
```

1. **Browser Pages (`static/`)**: `index.html`, `register.html`, `customer.html`, `open-account.html`, `history.html`, and `admin.html` use `app.js` and `style.css` to send HTTP Basic requests and render account, transaction, and admin views.
2. **Security (`SecurityConfig`, `CustomerUserDetailsService`)**: Filters incoming requests before controllers, enforcing public routes, `CUSTOMER`/`ADMIN` access rules, and `BCryptPasswordEncoder` authentication via `CustomerRepository`.
3. **Controllers (`TransactionController`, `AuthController`, `AccountController`, `AuditController`, `FailedTransactionController`, `ReportController`, `HealthController`)**: Expose REST endpoints, validate registration/request DTOs (`RegisterRequest`, `DepositRequest`, `TransferRequest`), and map exceptions to HTTP responses via `GlobalExceptionHandler`.
4. **Services & Worker (`TransactionService`, `TransactionWorker`, `AuditService`, `TransactionLogger`)**: `TransactionService` wraps calls in timing, `AuditService` (`REQUIRES_NEW`), and `TransactionLogger` outside the DB transaction, while `TransactionWorker` executes `@Transactional` deposits, withdrawals, and transfers with `checkOwnership`, duplicate checks, and `PESSIMISTIC_WRITE` locking.
5. **Repositories & Database (`AccountRepository`, `CustomerRepository`, `TransactionRepository`, `AuditRepository`, `FailedTransactionRepository`, PostgreSQL)**: Persist and query `customer`, `account`, `transaction`, `transaction_audit`, and `failed_transaction` in PostgreSQL (`banking_db`), alongside `JdbcTemplate` reporting queries in `ReportController`.
