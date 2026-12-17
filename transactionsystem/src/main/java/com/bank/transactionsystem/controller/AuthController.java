package com.bank.transactionsystem.controller;

import com.bank.transactionsystem.dto.RegisterRequest;
import com.bank.transactionsystem.entity.Account;
import com.bank.transactionsystem.entity.Customer;
import com.bank.transactionsystem.repository.AccountRepository;
import com.bank.transactionsystem.repository.CustomerRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Auth", description = "Customer registration")
public class AuthController {

	private final CustomerRepository customerRepository;
	private final AccountRepository accountRepository;
	private final PasswordEncoder passwordEncoder;

	public AuthController(
			CustomerRepository customerRepository,
			AccountRepository accountRepository,
			PasswordEncoder passwordEncoder) {
		this.customerRepository = customerRepository;
		this.accountRepository = accountRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@PostMapping("/register")
	@Transactional
	public ResponseEntity<Map<String, Object>> register(@RequestBody RegisterRequest request) {
		String name = request.getName() != null ? request.getName().trim() : "";
		String email = request.getEmail() != null ? request.getEmail().trim().toLowerCase(Locale.ROOT) : "";
		String password = request.getPassword();

		if (name.isEmpty()) {
			return ResponseEntity.badRequest().body(Map.of("message", "Name is required"));
		}
		if (!email.contains("@")) {
			return ResponseEntity.badRequest().body(Map.of("message", "Valid email is required"));
		}
		if (password == null || password.length() < 8) {
			return ResponseEntity.badRequest().body(Map.of("message", "Password must be at least 8 characters"));
		}

		if (customerRepository.findByEmail(email).isPresent()) {
			return ResponseEntity.status(HttpStatus.CONFLICT)
					.body(Map.of("message", "Email already registered"));
		}

		Customer customer = new Customer();
		customer.setName(name);
		customer.setEmail(email);
		customer.setRole("CUSTOMER");
		customer.setPassword(passwordEncoder.encode(password));
		Customer savedCustomer = customerRepository.save(customer);

		Account account = new Account();
		account.setCustomerId(savedCustomer.getCustomerId());
		account.setBalance(BigDecimal.ZERO);
		account.setStatus("ACTIVE");
		Account savedAccount = accountRepository.save(account);

		return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
				"message", "Registration successful",
				"accountId", savedAccount.getAccountId()));
	}

}
