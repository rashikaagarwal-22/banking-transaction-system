-- 1. Top 10 accounts by transaction volume
SELECT
    a.account_id,
    COUNT(t.id) AS transaction_count
FROM account a
JOIN transaction t
    ON a.account_id = t.source_account_id
    OR a.account_id = t.destination_account_id
GROUP BY a.account_id
ORDER BY transaction_count DESC
LIMIT 10;

-- 2. Failed transactions grouped by reason
SELECT
    error_category,
    COUNT(*) AS failure_count
FROM failed_transaction
GROUP BY error_category
ORDER BY failure_count DESC;

-- 3. Daily transaction amount by type
SELECT
    created_at::date AS transaction_date,
    type,
    SUM(amount) AS total_amount,
    COUNT(*) AS transaction_count
FROM transaction
WHERE status = 'SUCCESS'
GROUP BY created_at::date, type
ORDER BY transaction_date, type;

-- 4. Accounts with more than N transactions
SELECT
    a.account_id,
    COUNT(t.id) AS transaction_count
FROM account a
JOIN transaction t
    ON a.account_id = t.source_account_id
    OR a.account_id = t.destination_account_id
GROUP BY a.account_id
HAVING COUNT(t.id) > 5
ORDER BY transaction_count DESC;

-- 5. Complete transaction history for a customer
SELECT
    c.name AS customer_name,
    a.account_id,
    t.transaction_id,
    t.type,
    t.amount,
    t.status,
    t.created_at
FROM customer c
JOIN account a
    ON a.customer_id = c.customer_id
JOIN transaction t
    ON a.account_id = t.source_account_id
    OR a.account_id = t.destination_account_id
WHERE c.customer_id = 2
ORDER BY t.created_at;
