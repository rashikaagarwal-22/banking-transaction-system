package com.bank.transactionsystem.service;

import com.bank.transactionsystem.entity.TransactionRecord;
import com.bank.transactionsystem.exception.AccountNotFoundException;
import com.bank.transactionsystem.exception.DuplicateTransactionException;
import com.bank.transactionsystem.exception.InsufficientBalanceException;
import java.math.BigDecimal;
import java.util.function.Supplier;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

@Service
public class TransactionService {

	private final TransactionWorker transactionWorker;
	private final AuditService auditService;
	private final TransactionLogger transactionLogger;

	public TransactionService(
			TransactionWorker transactionWorker,
			AuditService auditService,
			TransactionLogger transactionLogger) {
		this.transactionWorker = transactionWorker;
		this.auditService = auditService;
		this.transactionLogger = transactionLogger;
	}

	public TransactionRecord deposit(Long accountId, BigDecimal amount, String transactionId) {
		return executeWithAudit(transactionId, "DEPOSIT", accountId,
				() -> transactionWorker.deposit(accountId, amount, transactionId));
	}

	public TransactionRecord withdraw(Long accountId, BigDecimal amount, String transactionId) {
		return executeWithAudit(transactionId, "WITHDRAWAL", accountId,
				() -> transactionWorker.withdraw(accountId, amount, transactionId));
	}

	public TransactionRecord transfer(
			Long sourceAccountId,
			Long destinationAccountId,
			BigDecimal amount,
			String transactionId) {
		return executeWithAudit(transactionId, "TRANSFER", sourceAccountId,
				() -> transactionWorker.transfer(sourceAccountId, destinationAccountId, amount, transactionId));
	}

	private TransactionRecord executeWithAudit(
			String transactionId,
			String operation,
			Long accountId,
			Supplier<TransactionRecord> action) {
		long startTime = System.currentTimeMillis();
		try {
			TransactionRecord savedRecord = action.get();
			long durationMs = System.currentTimeMillis() - startTime;
			auditService.record(transactionId, operation, accountId, "SUCCESS", null, durationMs);
			transactionLogger.success(transactionId, operation, accountId, durationMs);
			return savedRecord;
		} catch (RuntimeException ex) {
			long durationMs = System.currentTimeMillis() - startTime;
			String result = isBusinessRejection(ex) ? "REJECTED" : "FAILED";
			auditService.record(transactionId, operation, accountId, result, ex.getMessage(), durationMs);
			auditService.recordFailure(transactionId, operation, ex);
			transactionLogger.failure(
					transactionId, operation, accountId, result, durationMs, auditService.categoryFor(ex));
			throw ex;
		}
	}

	private boolean isBusinessRejection(RuntimeException ex) {
		return ex instanceof IllegalArgumentException
				|| ex instanceof AccountNotFoundException
				|| ex instanceof InsufficientBalanceException
				|| ex instanceof DuplicateTransactionException
				|| ex instanceof AccessDeniedException;
	}

}
