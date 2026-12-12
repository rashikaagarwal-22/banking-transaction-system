package com.bank.transactionsystem.controller;

import com.bank.transactionsystem.entity.Account;
import com.bank.transactionsystem.entity.Customer;
import com.bank.transactionsystem.repository.AccountRepository;
import com.bank.transactionsystem.repository.CustomerRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.GetMapping;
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

	@GetMapping("/mine")
	public List<Account> getMyAccounts(Authentication authentication) {
		String email = authentication.getName();
		Customer customer = customerRepository.findByEmail(email)
				.orElseThrow(() -> new UsernameNotFoundException("Customer not found: " + email));
		return accountRepository.findByCustomerId(customer.getCustomerId());
	}

}
