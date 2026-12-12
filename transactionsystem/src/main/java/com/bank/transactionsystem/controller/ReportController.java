package com.bank.transactionsystem.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Reports", description = "Administrative reporting endpoints")
public class ReportController {

	private static final String FAILED_BY_REASON_SQL = """
			SELECT error_category, COUNT(*) AS failure_count
			FROM failed_transaction
			GROUP BY error_category
			ORDER BY failure_count DESC
			""";

	private final JdbcTemplate jdbcTemplate;

	public ReportController(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	@GetMapping("/failed-by-reason")
	public List<Map<String, Object>> getFailedByReason() {
		return jdbcTemplate.queryForList(FAILED_BY_REASON_SQL);
	}

}
