package com.bank.transactionsystem.config;

import com.bank.transactionsystem.entity.Customer;
import com.bank.transactionsystem.repository.CustomerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class PasswordSeeder implements CommandLineRunner {

	private static final Logger log = LoggerFactory.getLogger(PasswordSeeder.class);

	private final CustomerRepository customerRepository;
	private final PasswordEncoder passwordEncoder;

	public PasswordSeeder(CustomerRepository customerRepository, PasswordEncoder passwordEncoder) {
		this.customerRepository = customerRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	public void run(String... args) {
		int updatedCount = 0;
		for (Customer customer : customerRepository.findAll()) {
			if (customer.getPassword() == null) {
				customer.setPassword(passwordEncoder.encode("password123"));
				customerRepository.save(customer);
				updatedCount++;
			}
		}
		log.info("Updated default password for {} customer(s)", updatedCount);
	}

}
