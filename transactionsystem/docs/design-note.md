# Design Note

## Locking choice

`AccountRepository.findByAccountIdForUpdate` uses `@Lock(LockModeType.PESSIMISTIC_WRITE)` with `@Query("select a from Account a where a.accountId = :accountId")`, which issues `SELECT ... FOR UPDATE` in PostgreSQL. `TransactionWorker` acquires this row-level write lock inside `@Transactional` methods (`deposit`, `withdraw`, and `transfer`) before reading or modifying account balances. Pessimistic locking was chosen so concurrent requests touching the same account serialize on the database lock instead of failing with optimistic version conflicts that require client retries.

## Preventing lost updates

Without row locking, two concurrent operations on the same account could read the same starting balance and overwrite each other's updates when committing. Because `TransactionWorker.deposit`, `withdraw`, and `transfer` all load target accounts through `AccountRepository.findByAccountIdForUpdate`, PostgreSQL blocks any concurrent transaction from reading the locked `account` row until the lock holder commits or rolls back. The waiting transaction then observes the committed balance, computes its `BigDecimal` addition or subtraction, and saves the updated state.

## Preventing dirty or inconsistent results

Each operation in `TransactionWorker` runs inside a single Spring `@Transactional` boundary covering ownership verification (`checkOwnership`), input and status validation, account balance updates, and saving the `TransactionRecord`. If any step throws an exception such as `AccountNotFoundException`, `InsufficientBalanceException`, `IllegalArgumentException`, `DuplicateTransactionException`, or `AccessDeniedException`, Spring rolls back the entire transaction so no partial balance changes or `transaction` rows are committed. Coupled with row-level `FOR UPDATE` locks and PostgreSQL's `READ COMMITTED` visibility, concurrent readers never see uncommitted intermediate transfer states.

## Preventing negative balances

In both `TransactionWorker.withdraw` and `TransactionWorker.transfer`, the balance check (`account.getBalance().compareTo(amount) < 0`) is executed only after acquiring the `PESSIMISTIC_WRITE` lock on the account, throwing `InsufficientBalanceException` when funds are insufficient. Running this check under the row lock ensures two concurrent withdrawals cannot both pass against the same initial balance, as verified by `ConcurrencyTest.onlyOneWithdrawalSucceeds`. At the database layer, `db/schema.sql` reinforces this invariant with `CHECK (balance >= 0)` on `account.balance` (and `CHECK (amount > 0)` on `transaction.amount`).

## Preventing deadlocks

A transfer modifies two `account` rows (`sourceAccountId` and `destinationAccountId`), which can deadlock if concurrent transfers acquire locks in opposite orders. `TransactionWorker.transfer` rejects equal source and destination IDs, orders the two IDs into `firstId` (lower) and `secondId` (higher), and calls `lockAccountOrThrow` (`findByAccountIdForUpdate`) on the lower account ID first and the higher ID second. Because every transfer acquires locks in the same ascending ID order, circular wait cycles between concurrent transfers are prevented.

## Idempotency

Every transaction request supplies a `transactionId` (generated client-side with `crypto.randomUUID()` in the web UI). Before updating any balance, `TransactionWorker` checks `transactionRepository.existsByTransactionId(transactionId)` and throws `DuplicateTransactionException` (mapped to HTTP `409` by `GlobalExceptionHandler`) if the ID has already been processed. In `db/schema.sql`, `transaction_id VARCHAR(50) NOT NULL UNIQUE` provides a database-level uniqueness guarantee if two requests with the same ID race concurrently before commit.

## Audit and failure handling

`TransactionService` is not `@Transactional`; it records the start timestamp, invokes `TransactionWorker` inside a `try/catch` block, and performs auditing and logging after the database transaction finishes. On success or exception, `TransactionService` calls `AuditService.record` (`@Transactional(propagation = Propagation.REQUIRES_NEW)`) to persist a `TransactionAudit` row (`SUCCESS`, `REJECTED`, or `FAILED` with thread name and duration), calls `AuditService.recordFailure` on exceptions to record a categorized `FailedTransaction` row via `AuditService.categoryFor`, and writes structured logs via `TransactionLogger`. Both `AuditService.record` and `AuditService.recordFailure` catch and log any persistence errors internally so an audit failure never breaks the caller's main operation.

## Issue found and fixed

Originally, `@Transactional` was placed directly on `TransactionService`, which invoked `AuditService` (`Propagation.REQUIRES_NEW`) while the outer transaction was still open. Under concurrency (`10+` threads) with a `10`-connection Hikari pool, each thread held one connection for the outer transaction while waiting for a second connection from the exhausted pool for the nested audit transaction, causing a connection-pool deadlock. Extracting the `@Transactional` business methods into `TransactionWorker` and keeping `TransactionService` non-transactional ensured the outer transaction commits or rolls back and returns its connection to the pool before `AuditService` acquires a connection, resolving the deadlock.
