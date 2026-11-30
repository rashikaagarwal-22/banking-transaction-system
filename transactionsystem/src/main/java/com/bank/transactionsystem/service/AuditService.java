package com.bank.transactionsystem.service;

import com.bank.transactionsystem.entity.FailedTransaction;
import com.bank.transactionsystem.entity.TransactionAudit;
import com.bank.transactionsystem.exception.AccountNotFoundException;
import com.bank.transactionsystem.exception.DuplicateTransactionException;
import com.bank.transactionsystem.exception.InsufficientBalanceException;
import com.bank.transactionsystem.repository.AuditRepository;
import com.bank.transactionsystem.repository.FailedTransactionRepository;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

	private static final Logger log = LoggerFactory.getLogger(AuditService.class);

	private final AuditRepository auditRepository;
	private final FailedTransactionRepository failedTransactionRepository;

	public AuditService(
			AuditRepository auditRepository,
			FailedTransactionRepository failedTransactionRepository) {
		this.auditRepository = auditRepository;
		this.failedTransactionRepository = failedTransactionRepository;
	}

	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void record(
			String transactionId,
			String operation,
			Long accountId,
			String result,
			String reason,
			long durationMs) {
		try {
			TransactionAudit audit = new TransactionAudit();
			audit.setTransactionId(transactionId);
			audit.setOperation(operation);
			audit.setAccountId(accountId);
			audit.setResult(result);
			audit.setReason(reason);
			audit.setThreadName(Thread.currentThread().getName());
			audit.setDurationMs(durationMs);
			audit.setCreatedAt(LocalDateTime.now());
			auditRepository.save(audit);
		} catch (Exception ex) {
			log.error("Failed to persist audit record for transactionId={} operation={}",
					transactionId, operation, ex);
		}
	}

	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void recordFailure(String transactionId, String operation, Exception e) {
		try {
			FailedTransaction failed = new FailedTransaction();
			failed.setTransactionId(transactionId);
			failed.setOperation(operation);
			failed.setErrorCategory(categoryFor(e));
			String reason = e != null ? e.getMessage() : null;
			if (reason != null && reason.length() > 255) {
				reason = reason.substring(0, 255);
			}
			failed.setReason(reason);
			failed.setCreatedAt(LocalDateTime.now());
			failedTransactionRepository.save(failed);
		} catch (Exception ex) {
			log.error("Failed to persist failed transaction record for transactionId={} operation={}",
					transactionId, operation, ex);
		}
	}

	public String categoryFor(Exception e) {
		if (e instanceof InsufficientBalanceException) {
			return "INSUFFICIENT_BALANCE";
		}
		if (e instanceof AccountNotFoundException) {
			return "ACCOUNT_NOT_FOUND";
		}
		if (e instanceof DuplicateTransactionException) {
			return "DUPLICATE_TRANSACTION";
		}
		if (e instanceof IllegalArgumentException) {
			return "INVALID_REQUEST";
		}
		if (e instanceof AccessDeniedException) {
			return "ACCESS_DENIED";
		}
		return "SYSTEM_ERROR";
	}

}
