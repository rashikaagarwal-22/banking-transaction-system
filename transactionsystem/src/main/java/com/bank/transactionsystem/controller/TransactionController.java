package com.bank.transactionsystem.controller;

import com.bank.transactionsystem.dto.DepositRequest;
import com.bank.transactionsystem.dto.TransferRequest;
import com.bank.transactionsystem.entity.Account;
import com.bank.transactionsystem.entity.Customer;
import com.bank.transactionsystem.entity.TransactionRecord;
import com.bank.transactionsystem.repository.AccountRepository;
import com.bank.transactionsystem.repository.CustomerRepository;
import com.bank.transactionsystem.repository.TransactionRepository;
import com.bank.transactionsystem.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transactions")
@Tag(name = "Transactions", description = "Deposit, withdrawal, and transfer operations")
public class TransactionController {

	private final TransactionService transactionService;
	private final TransactionRepository transactionRepository;
	private final AccountRepository accountRepository;
	private final CustomerRepository customerRepository;

	public TransactionController(
			TransactionService transactionService,
			TransactionRepository transactionRepository,
			AccountRepository accountRepository,
			CustomerRepository customerRepository) {
		this.transactionService = transactionService;
		this.transactionRepository = transactionRepository;
		this.accountRepository = accountRepository;
		this.customerRepository = customerRepository;
	}

	@PostMapping("/deposit")
	@Operation(summary = "Deposit funds into an account")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Deposit completed successfully"),
			@ApiResponse(responseCode = "400", description = "Invalid amount or inactive account"),
			@ApiResponse(responseCode = "403", description = "Caller does not own the target account"),
			@ApiResponse(responseCode = "404", description = "Account not found"),
			@ApiResponse(responseCode = "409", description = "Duplicate transaction ID")
	})
	public TransactionRecord deposit(@RequestBody DepositRequest request) {
		return transactionService.deposit(
				request.getAccountId(),
				request.getAmount(),
				request.getTransactionId());
	}

	@PostMapping("/withdraw")
	@Operation(summary = "Withdraw funds from an account")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Withdrawal completed successfully"),
			@ApiResponse(responseCode = "400", description = "Invalid amount, inactive account, or insufficient balance"),
			@ApiResponse(responseCode = "403", description = "Caller does not own the target account"),
			@ApiResponse(responseCode = "404", description = "Account not found"),
			@ApiResponse(responseCode = "409", description = "Duplicate transaction ID")
	})
	public TransactionRecord withdraw(@RequestBody DepositRequest request) {
		return transactionService.withdraw(
				request.getAccountId(),
				request.getAmount(),
				request.getTransactionId());
	}

	@PostMapping("/transfer")
	@Operation(summary = "Transfer funds between two accounts")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Transfer completed successfully"),
			@ApiResponse(responseCode = "400", description = "Invalid request, inactive account, or insufficient balance"),
			@ApiResponse(responseCode = "403", description = "Caller does not own the source account"),
			@ApiResponse(responseCode = "404", description = "Source or destination account not found"),
			@ApiResponse(responseCode = "409", description = "Duplicate transaction ID")
	})
	public TransactionRecord transfer(@RequestBody TransferRequest request) {
		return transactionService.transfer(
				request.getSourceAccountId(),
				request.getDestinationAccountId(),
				request.getAmount(),
				request.getTransactionId());
	}

	@GetMapping("/history")
	@Operation(summary = "Get recent transaction history for the logged-in user or all accounts for admin")
	public List<TransactionRecord> history(Authentication authentication) {
		boolean isAdmin = authentication.getAuthorities().stream()
				.anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
		if (isAdmin) {
			return transactionRepository.findAll(
					PageRequest.of(0, 100, Sort.by(Sort.Direction.DESC, "createdAt")))
					.getContent();
		}

		String email = authentication.getName();
		Customer customer = customerRepository.findByEmail(email)
				.orElseThrow(() -> new UsernameNotFoundException("Customer not found: " + email));
		List<Long> accountIds = accountRepository.findByCustomerId(customer.getCustomerId()).stream()
				.map(Account::getAccountId)
				.toList();
		if (accountIds.isEmpty()) {
			return List.of();
		}

		return transactionRepository.findHistoryForAccounts(accountIds, PageRequest.of(0, 100));
	}

}
