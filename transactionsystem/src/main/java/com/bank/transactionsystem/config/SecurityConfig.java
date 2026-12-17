package com.bank.transactionsystem.config;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.RequestMatcher;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		AuthenticationEntryPoint apiEntryPoint = (request, response, authException) -> {
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			response.setContentType(MediaType.APPLICATION_JSON_VALUE);
			response.getWriter().write("{\"message\":\"Invalid email or password\"}");
		};
		RequestMatcher apiRequestMatcher = request ->
				request.getRequestURI().startsWith(request.getContextPath() + "/api/");

		http
				.csrf(csrf -> csrf.disable())
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(
								"/",
								"/index.html",
								"/register.html",
								"/open-account.html",
								"/customer.html",
								"/history.html",
								"/admin.html",
								"/app.js",
								"/style.css",
								"/api/health",
								"/swagger-ui/**",
								"/swagger-ui.html",
								"/v3/api-docs/**")
						.permitAll()
						.requestMatchers(HttpMethod.POST, "/api/auth/register").permitAll()
						.requestMatchers("/api/audit/**", "/api/failed/**").hasRole("ADMIN")
						.requestMatchers("/api/transactions/**").hasAnyRole("CUSTOMER", "ADMIN")
						.anyRequest().authenticated())
				.exceptionHandling(ex -> ex
						.defaultAuthenticationEntryPointFor(apiEntryPoint, apiRequestMatcher))
				.httpBasic(basic -> basic.authenticationEntryPoint(apiEntryPoint));
		return http.build();
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

}
