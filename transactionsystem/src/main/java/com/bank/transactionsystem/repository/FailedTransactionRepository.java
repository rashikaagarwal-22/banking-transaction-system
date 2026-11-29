package com.bank.transactionsystem.repository;

import com.bank.transactionsystem.entity.FailedTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FailedTransactionRepository extends JpaRepository<FailedTransaction, Long> {
}
