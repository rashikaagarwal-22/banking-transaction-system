package com.bank.transactionsystem.repository;

import com.bank.transactionsystem.entity.TransactionAudit;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditRepository extends JpaRepository<TransactionAudit, Long> {

	List<TransactionAudit> findByTransactionId(String transactionId);

}
