package com.bank.transactionsystem.controller;

import com.bank.transactionsystem.dto.DepositRequest;
import com.bank.transactionsystem.dto.TransferRequest;
import com.bank.transactionsystem.entity.TransactionRecord;
import com.bank.transactionsystem.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transactions")
@Tag(name = "Transactions", description = "Deposit, withdrawal, and transfer operations")
public class TransactionController {

	private final TransactionService transactionService;

	public TransactionController(TransactionService transactionService) {
		this.transactionService = transactionService;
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

}
