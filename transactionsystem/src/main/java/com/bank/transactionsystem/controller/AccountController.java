package com.bank.transactionsystem.controller;

import com.bank.transactionsystem.entity.Account;
import com.bank.transactionsystem.entity.Customer;
import com.bank.transactionsystem.repository.AccountRepository;
import com.bank.transactionsystem.repository.CustomerRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/accounts")
@Tag(name = "Accounts", description = "Account lookup endpoints")
public class AccountController {

	private final AccountRepository accountRepository;
	private final CustomerRepository customerRepository;

	public AccountController(
			AccountRepository accountRepository,
			CustomerRepository customerRepository) {
		this.accountRepository = accountRepository;
		this.customerRepository = customerRepository;
	}

	@GetMapping
	@PreAuthorize("hasRole('ADMIN')")
	public List<Account> getAllAccounts() {
		return accountRepository.findAll();
	}

	@GetMapping("/me")
	public Map<String, String> getCurrentUser(Authentication authentication) {
		Customer customer = findLoggedInCustomer(authentication);
		return Map.of(
				"name", customer.getName() != null ? customer.getName() : "",
				"email", customer.getEmail() != null ? customer.getEmail() : "",
				"role", customer.getRole() != null ? customer.getRole() : "");
	}

	@GetMapping("/mine")
	public List<Account> getMyAccounts(Authentication authentication) {
		Customer customer = findLoggedInCustomer(authentication);
		return accountRepository.findByCustomerId(customer.getCustomerId());
	}

	@PostMapping("/open")
	public Account openAccount(Authentication authentication) {
		Customer customer = findLoggedInCustomer(authentication);
		Account account = new Account();
		account.setCustomerId(customer.getCustomerId());
		account.setBalance(BigDecimal.ZERO);
		account.setStatus("ACTIVE");
		return accountRepository.save(account);
	}

	private Customer findLoggedInCustomer(Authentication authentication) {
		String email = authentication.getName();
		return customerRepository.findByEmail(email)
				.orElseThrow(() -> new UsernameNotFoundException("Customer not found: " + email));
	}

}
