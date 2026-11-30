package com.bank.transactionsystem.service;

import com.bank.transactionsystem.entity.Account;
import com.bank.transactionsystem.entity.Customer;
import com.bank.transactionsystem.entity.TransactionRecord;
import com.bank.transactionsystem.exception.AccountNotFoundException;
import com.bank.transactionsystem.exception.DuplicateTransactionException;
import com.bank.transactionsystem.exception.InsufficientBalanceException;
import com.bank.transactionsystem.repository.AccountRepository;
import com.bank.transactionsystem.repository.CustomerRepository;
import com.bank.transactionsystem.repository.TransactionRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.function.Supplier;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransactionService {

	private final AccountRepository accountRepository;
	private final CustomerRepository customerRepository;
	private final TransactionRepository transactionRepository;
	private final AuditService auditService;
	private final TransactionLogger transactionLogger;

	public TransactionService(
			AccountRepository accountRepository,
			CustomerRepository customerRepository,
			TransactionRepository transactionRepository,
			AuditService auditService,
			TransactionLogger transactionLogger) {
		this.accountRepository = accountRepository;
		this.customerRepository = customerRepository;
		this.transactionRepository = transactionRepository;
		this.auditService = auditService;
		this.transactionLogger = transactionLogger;
	}

	@Transactional
	public TransactionRecord deposit(Long accountId, BigDecimal amount, String transactionId) {
		return executeWithAudit(transactionId, "DEPOSIT", accountId, () -> {
			checkOwnership(accountId);
			Account account = validateAndLockAccount(accountId, amount, transactionId);

			account.setBalance(account.getBalance().add(amount));
			accountRepository.save(account);

			return saveTransactionRecord(transactionId, "DEPOSIT", amount, null, accountId);
		});
	}

	@Transactional
	public TransactionRecord withdraw(Long accountId, BigDecimal amount, String transactionId) {
		return executeWithAudit(transactionId, "WITHDRAWAL", accountId, () -> {
			checkOwnership(accountId);
			Account account = validateAndLockAccount(accountId, amount, transactionId);

			if (account.getBalance().compareTo(amount) < 0) {
				throw new InsufficientBalanceException("Insufficient balance for account: " + accountId);
			}

			account.setBalance(account.getBalance().subtract(amount));
			accountRepository.save(account);

			return saveTransactionRecord(transactionId, "WITHDRAWAL", amount, accountId, null);
		});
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

	@Transactional
	public TransactionRecord transfer(
			Long sourceAccountId,
			Long destinationAccountId,
			BigDecimal amount,
			String transactionId) {
		return executeWithAudit(transactionId, "TRANSFER", sourceAccountId, () -> {
			checkOwnership(sourceAccountId);
			if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
				throw new IllegalArgumentException("Transfer amount must be positive");
			}

			if (sourceAccountId == null || destinationAccountId == null || sourceAccountId.equals(destinationAccountId)) {
				throw new IllegalArgumentException("Source and destination accounts must be valid and distinct");
			}

			if (transactionRepository.existsByTransactionId(transactionId)) {
				throw new DuplicateTransactionException("Duplicate transactionId: " + transactionId);
			}

			Long firstId = sourceAccountId < destinationAccountId ? sourceAccountId : destinationAccountId;
			Long secondId = sourceAccountId < destinationAccountId ? destinationAccountId : sourceAccountId;

			Account firstAccount = lockAccountOrThrow(firstId);
			Account secondAccount = lockAccountOrThrow(secondId);

			Account sourceAccount = sourceAccountId.equals(firstId) ? firstAccount : secondAccount;
			Account destinationAccount = destinationAccountId.equals(firstId) ? firstAccount : secondAccount;

			requireActiveAccount(sourceAccount);
			requireActiveAccount(destinationAccount);

			if (sourceAccount.getBalance().compareTo(amount) < 0) {
				throw new InsufficientBalanceException("Insufficient balance for account: " + sourceAccountId);
			}

			sourceAccount.setBalance(sourceAccount.getBalance().subtract(amount));
			destinationAccount.setBalance(destinationAccount.getBalance().add(amount));
			accountRepository.save(sourceAccount);
			accountRepository.save(destinationAccount);

			return saveTransactionRecord(
					transactionId, "TRANSFER", amount, sourceAccountId, destinationAccountId);
		});
	}

	private void checkOwnership(Long accountId) {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || accountId == null) {
			return;
		}

		boolean isAdmin = authentication.getAuthorities().stream()
				.anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
		if (isAdmin) {
			return;
		}

		Account account = accountRepository.findById(accountId)
				.orElseThrow(() -> new AccountNotFoundException("Account not found: " + accountId));
		Customer owner = customerRepository.findById(account.getCustomerId())
				.orElseThrow(() -> new AccessDeniedException("Account owner not found"));

		if (!authentication.getName().equals(owner.getEmail())) {
			throw new AccessDeniedException("Access denied for account: " + accountId);
		}
	}

	private Account lockAccountOrThrow(Long accountId) {
		return accountRepository.findByAccountIdForUpdate(accountId)
				.orElseThrow(() -> new AccountNotFoundException("Account not found: " + accountId));
	}

	private void requireActiveAccount(Account account) {
		if (!"ACTIVE".equals(account.getStatus())) {
			throw new IllegalArgumentException("Account is not ACTIVE: " + account.getAccountId());
		}
	}

	private Account validateAndLockAccount(Long accountId, BigDecimal amount, String transactionId) {
		if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
			throw new IllegalArgumentException("Transaction amount must be positive");
		}

		if (transactionRepository.existsByTransactionId(transactionId)) {
			throw new DuplicateTransactionException("Duplicate transactionId: " + transactionId);
		}

		Account account = accountRepository.findByAccountIdForUpdate(accountId)
				.orElseThrow(() -> new AccountNotFoundException("Account not found: " + accountId));

		if (!"ACTIVE".equals(account.getStatus())) {
			throw new IllegalArgumentException("Account is not ACTIVE: " + accountId);
		}

		return account;
	}

	private TransactionRecord saveTransactionRecord(
			String transactionId,
			String type,
			BigDecimal amount,
			Long sourceAccountId,
			Long destinationAccountId) {
		TransactionRecord record = new TransactionRecord();
		record.setTransactionId(transactionId);
		record.setType(type);
		record.setAmount(amount);
		record.setStatus("SUCCESS");
		record.setSourceAccountId(sourceAccountId);
		record.setDestinationAccountId(destinationAccountId);
		record.setCreatedAt(LocalDateTime.now());
		return transactionRepository.save(record);
	}

}
