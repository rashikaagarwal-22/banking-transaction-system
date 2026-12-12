package com.bank.transactionsystem.controller;

import com.bank.transactionsystem.entity.TransactionAudit;
import com.bank.transactionsystem.repository.AuditRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/audit")
@Tag(name = "Audit", description = "Transaction audit log queries")
public class AuditController {

	private final AuditRepository auditRepository;

	public AuditController(AuditRepository auditRepository) {
		this.auditRepository = auditRepository;
	}

	@GetMapping("/{transactionId}")
	public List<TransactionAudit> getByTransactionId(@PathVariable String transactionId) {
		return auditRepository.findByTransactionId(transactionId);
	}

	@GetMapping
	public List<TransactionAudit> getLatestAudits() {
		return auditRepository.findAll(
				PageRequest.of(0, 50, Sort.by(Sort.Direction.DESC, "createdAt")))
				.getContent();
	}

}
