package com.bank.transactionsystem.service;

import com.bank.transactionsystem.entity.TransactionAudit;
import com.bank.transactionsystem.repository.AuditRepository;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

	private static final Logger log = LoggerFactory.getLogger(AuditService.class);

	private final AuditRepository auditRepository;

	public AuditService(AuditRepository auditRepository) {
		this.auditRepository = auditRepository;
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

}
