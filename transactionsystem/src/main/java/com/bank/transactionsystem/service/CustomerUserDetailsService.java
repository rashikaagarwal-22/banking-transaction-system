package com.bank.transactionsystem.service;

import com.bank.transactionsystem.entity.Customer;
import com.bank.transactionsystem.repository.CustomerRepository;
import java.util.List;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomerUserDetailsService implements UserDetailsService {

	private final CustomerRepository customerRepository;

	public CustomerUserDetailsService(CustomerRepository customerRepository) {
		this.customerRepository = customerRepository;
	}

	@Override
	public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
		Customer customer = customerRepository.findByEmail(email)
				.orElseThrow(() -> new UsernameNotFoundException("Customer not found: " + email));

		String password = customer.getPassword() != null ? customer.getPassword() : "";
		return new User(
				customer.getEmail(),
				password,
				List.of(new SimpleGrantedAuthority("ROLE_" + customer.getRole())));
	}

}
