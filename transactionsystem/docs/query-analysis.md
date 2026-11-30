# Query analysis

## Before load test (175 transactions, 72 failed rows)

| Query | Plan | Execution time | Observation |
|---|---|---|---|
| Customer history (account = 2) | Seq Scan | 0.132 ms | Table is tiny, so scanning all rows is cheaper than an index lookup. |
| Duplicate check (transaction_id) | Seq Scan | 0.122 ms | Unique index exists, but the planner skips it at this size. |
| Failed by reason | HashAggregate + Seq Scan | 0.235 ms | Groups 72 rows in memory; no index needed. |
