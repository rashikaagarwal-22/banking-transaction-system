# Performance Analysis

## Results summary

Each run executed `49020` successful operations and `980` rejected operations across `1`, `5`, `10`, and `20` threads:

- **1 thread:** `25.082 s`, `1993.44 TPS` — DB bottleneck: `CPU/none (44.3%)`, `Client/ClientRead (33.0%)`
- **5 threads:** `6.842 s`, `7307.99 TPS` — DB bottleneck: `CPU/none (50.0%)`, `Client/ClientRead (23.8%)`
- **10 threads:** `5.436 s`, `9197.31 TPS` — DB bottleneck: `CPU/none (38.4%)`, `Client/ClientRead (33.6%)`
- **20 threads:** `5.565 s`, `8984.22 TPS` — DB bottleneck: `CPU/none (40.8%)`, `Client/ClientRead (29.9%)`

Throughput rose sharply from `1` to `5` threads and peaked at `10` threads (`9197.31 TPS`), then slightly dipped at `20` threads (`8984.22 TPS`).

## Why returns diminish

- **Connection pool limit (supported):** With the default pool of `10` connections, adding threads beyond `10` (`20` threads) yielded no gain (`5.436 s` / `9197.31 TPS` at `10` threads vs. `5.565 s` / `8984.22 TPS` at `20` threads). In the pool size experiment at `20` threads, raising the pool from `10` to `30` consistently improved throughput.
- **Coordination and client-side overhead (supported):** Across all runs, `CPU/none` (`38.4%`–`50.0%`) and `Client/ClientRead` (`23.8%`–`33.6%`) were the top two `pg_stat_activity` states. Active database connections spent a large share of time waiting for the application/JVM to send the next query or close the transaction rather than waiting on database internals.
- **Row-lock contention (not supported by the data):** No `Lock` wait events appeared in the top two `DB bottleneck` entries at `1`, `5`, `10`, or `20` threads.
- **Disk I/O (not supported by the data):** No `IO` wait events appeared in the top two `DB bottleneck` entries at any thread count.

## Pool size experiment

Running the `20`-thread workload (`49020` successes, `980` failures) with Hikari maximum pool sizes of `10` and `30` produced:

- **Pool size 10:** `9.072 s` (`5511.48 TPS`) and `8.654 s` (`5777.73 TPS`)
- **Pool size 30:** `7.383 s` (`6772.43 TPS`) and `7.505 s` (`6662.49 TPS`)

Increasing the pool from `10` to `30` reduced run time and increased TPS in both trials, confirming that `10` connections constrained `20`-thread concurrency.

## Issue found

With a pool of `10` connections, nested audit transactions (`REQUIRES_NEW` invoked inside an active outer transaction) caused a connection deadlock at `10+` threads because each thread held one connection while waiting for a second connection from the exhausted pool. This was fixed by moving the `@Transactional` boundary into `TransactionWorker` so `TransactionService` runs auditing outside the database transaction.

## Conclusion

Throughput scales cleanly up to `10` threads (`9197.31 TPS`) and is bounded beyond `10` threads by the `10`-connection Hikari pool and client/JVM round-trip wait time (`Client/ClientRead`), rather than database row locks or disk I/O. Raising the pool size to `30` at `20` threads improves throughput (`6772.43` / `6662.49 TPS` vs. `5511.48` / `5777.73 TPS`), while keeping audit persistence outside the main transaction prevents pool-exhaustion deadlocks.
