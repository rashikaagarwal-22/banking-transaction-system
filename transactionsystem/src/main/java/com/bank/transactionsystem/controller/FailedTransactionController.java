package com.bank.transactionsystem.controller;

import com.bank.transactionsystem.entity.FailedTransaction;
import com.bank.transactionsystem.repository.FailedTransactionRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/failed")
@Tag(name = "Failed Transactions", description = "Failed transaction log queries")
public class FailedTransactionController {

	private final FailedTransactionRepository failedTransactionRepository;

	public FailedTransactionController(FailedTransactionRepository failedTransactionRepository) {
		this.failedTransactionRepository = failedTransactionRepository;
	}

	@GetMapping
	public List<FailedTransaction> getLatestFailedTransactions() {
		return failedTransactionRepository.findAll(
				PageRequest.of(0, 50, Sort.by(Sort.Direction.DESC, "createdAt")))
				.getContent();
	}

}
