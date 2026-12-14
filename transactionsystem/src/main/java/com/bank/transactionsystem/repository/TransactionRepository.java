package com.bank.transactionsystem.repository;

import com.bank.transactionsystem.entity.TransactionRecord;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionRepository extends JpaRepository<TransactionRecord, Long> {

	boolean existsByTransactionId(String transactionId);

	@Query("""
			select t from TransactionRecord t
			where t.sourceAccountId in :accountIds
			   or t.destinationAccountId in :accountIds
			order by t.createdAt desc
			""")
	List<TransactionRecord> findHistoryForAccounts(
			@Param("accountIds") List<Long> accountIds,
			Pageable pageable);

}
