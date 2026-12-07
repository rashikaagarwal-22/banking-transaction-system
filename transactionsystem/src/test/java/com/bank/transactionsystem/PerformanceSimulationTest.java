package com.bank.transactionsystem;

import com.bank.transactionsystem.entity.Account;
import com.bank.transactionsystem.entity.Customer;
import com.bank.transactionsystem.repository.AccountRepository;
import com.bank.transactionsystem.repository.CustomerRepository;
import com.bank.transactionsystem.service.TransactionService;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("perf")
class PerformanceSimulationTest {

	@Autowired
	private TransactionService transactionService;

	@Autowired
	private AccountRepository accountRepository;

	@Autowired
	private CustomerRepository customerRepository;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Value("${spring.datasource.hikari.maximum-pool-size:10}")
	private int poolSize;

	private final AtomicInteger successCount = new AtomicInteger();
	private final AtomicInteger failureCount = new AtomicInteger();

	private List<Long> createAccounts(int count) {
		Long customerId = customerRepository.findAll().stream()
				.min(Comparator.comparing(Customer::getCustomerId))
				.orElseThrow(() -> new IllegalStateException("No customer found in database"))
				.getCustomerId();

		List<Account> accounts = new ArrayList<>(count);
		for (int i = 0; i < count; i++) {
			Account account = new Account();
			account.setCustomerId(customerId);
			account.setBalance(new BigDecimal("1000000"));
			account.setStatus("ACTIVE");
			accounts.add(account);
		}

		List<Account> savedAccounts = accountRepository.saveAll(accounts);
		List<Long> accountIds = new ArrayList<>(savedAccounts.size());
		for (Account saved : savedAccounts) {
			accountIds.add(saved.getAccountId());
		}
		return accountIds;
	}

	private List<Runnable> buildWorkload(List<Long> accountIds, int total, String runTag) {
		if (accountIds.size() < 2) {
			throw new IllegalArgumentException("At least 2 accounts are required for transfer workload");
		}

		successCount.set(0);
		failureCount.set(0);

		Random random = new Random(42);
		Authentication adminAuth = new UsernamePasswordAuthenticationToken(
				"admin@example.com",
				"password",
				List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
		List<Runnable> tasks = new ArrayList<>(total);

		for (int i = 0; i < total; i++) {
			String transactionId = runTag + "-" + i;
			boolean badRequest = random.nextInt(100) < 2;
			int opRoll = random.nextInt(100);
			BigDecimal amount = badRequest
					? new BigDecimal("99999999")
					: BigDecimal.valueOf(random.nextInt(500) + 1);

			int sourceIdx = random.nextInt(accountIds.size());
			Long sourceAccountId = accountIds.get(sourceIdx);
			int destIdx = (sourceIdx + 1 + random.nextInt(accountIds.size() - 1)) % accountIds.size();
			Long destinationAccountId = accountIds.get(destIdx);

			tasks.add(() -> {
				SecurityContext context = SecurityContextHolder.createEmptyContext();
				context.setAuthentication(adminAuth);
				SecurityContextHolder.setContext(context);
				try {
					if (badRequest || opRoll >= 40 && opRoll < 80) {
						transactionService.withdraw(sourceAccountId, amount, transactionId);
					} else if (opRoll < 40) {
						transactionService.deposit(sourceAccountId, amount, transactionId);
					} else {
						transactionService.transfer(sourceAccountId, destinationAccountId, amount, transactionId);
					}
					successCount.incrementAndGet();
				} catch (Exception ex) {
					failureCount.incrementAndGet();
				} finally {
					SecurityContextHolder.clearContext();
				}
			});
		}

		return tasks;
	}

	private static final String WAIT_EVENTS_SQL = """
			SELECT wait_event_type, wait_event, COUNT(*)
			FROM pg_stat_activity
			WHERE datname = 'banking_db'
			  AND state <> 'idle'
			  AND pid <> pg_backend_pid()
			GROUP BY 1, 2
			""";

	@Test
	void runComparison() throws InterruptedException, ExecutionException, IOException {
		int total = Integer.parseInt(System.getProperty("perf.total", "2000"));
		List<Long> accountIds = createAccounts(200);
		int[] threadCounts = {1, 5, 10, 20};

		StringBuilder markdown = new StringBuilder();
		markdown.append("| Threads | Time (s) | Successes | Failures | TPS | DB bottleneck |\n");
		markdown.append("| --- | --- | --- | --- | --- | --- |\n");

		for (int threads : threadCounts) {
			String runTag = "P" + threads + "-" + System.currentTimeMillis();
			List<Runnable> tasks = buildWorkload(accountIds, total, runTag);

			Map<String, Long> waitCounts = new ConcurrentHashMap<>();
			ExecutorService executor = Executors.newFixedThreadPool(threads);
			ScheduledExecutorService sampler = startDbWaitSampler(waitCounts);
			long startNanos = System.nanoTime();
			try {
				List<Future<?>> futures = new ArrayList<>(tasks.size());
				for (Runnable task : tasks) {
					futures.add(executor.submit(task));
				}
				for (Future<?> future : futures) {
					future.get();
				}
			} finally {
				stopSampler(sampler);
				executor.shutdownNow();
			}
			double seconds = (System.nanoTime() - startNanos) / 1_000_000_000.0;

			int successes = successCount.get();
			int failures = failureCount.get();
			double tps = seconds > 0 ? total / seconds : 0.0;
			String bottleneck = formatTopBottlenecks(waitCounts);

			assertEquals(total, successes + failures);

			System.out.printf(Locale.US,
					"threads=%d, time=%.3fs, successes=%d, failures=%d, TPS=%.2f, bottleneck=%s%n",
					threads, seconds, successes, failures, tps, bottleneck);

			markdown.append(String.format(Locale.US,
					"| %d | %.3f | %d | %d | %.2f | %s |\n",
					threads, seconds, successes, failures, tps, bottleneck));
		}

		Path outputPath = Path.of("docs/performance-results.md");
		Files.createDirectories(outputPath.getParent());
		Files.writeString(outputPath, markdown.toString());
	}

	@Test
	@EnabledIfSystemProperty(named = "perf.pool", matches = ".*")
	void runPoolSizeExperiment() throws InterruptedException, ExecutionException, IOException {
		int total = Integer.parseInt(System.getProperty("perf.total", "2000"));
		int threads = 20;
		List<Long> accountIds = createAccounts(200);
		String runTag = "POOL" + poolSize + "-" + System.currentTimeMillis();
		List<Runnable> tasks = buildWorkload(accountIds, total, runTag);

		ExecutorService executor = Executors.newFixedThreadPool(threads);
		long startNanos = System.nanoTime();
		try {
			List<Future<?>> futures = new ArrayList<>(tasks.size());
			for (Runnable task : tasks) {
				futures.add(executor.submit(task));
			}
			for (Future<?> future : futures) {
				future.get();
			}
		} finally {
			executor.shutdownNow();
		}
		double seconds = (System.nanoTime() - startNanos) / 1_000_000_000.0;

		int successes = successCount.get();
		int failures = failureCount.get();
		double tps = seconds > 0 ? total / seconds : 0.0;

		assertEquals(total, successes + failures);

		System.out.printf(Locale.US,
				"poolSize=%d, time=%.3fs, successes=%d, failures=%d, TPS=%.2f%n",
				poolSize, seconds, successes, failures, tps);

		Path outputPath = Path.of("docs/performance-results.md");
		Files.createDirectories(outputPath.getParent());
		String existing = Files.exists(outputPath) ? Files.readString(outputPath) : "";

		StringBuilder entry = new StringBuilder();
		if (!existing.contains("## Pool size experiment")) {
			if (!existing.isEmpty() && !existing.endsWith("\n")) {
				entry.append("\n");
			}
			entry.append("\n## Pool size experiment\n\n");
			entry.append("| Pool Size | Time (s) | Successes | Failures | TPS |\n");
			entry.append("| --- | --- | --- | --- | --- |\n");
		}
		entry.append(String.format(Locale.US,
				"| %d | %.3f | %d | %d | %.2f |\n",
				poolSize, seconds, successes, failures, tps));

		Files.writeString(outputPath, entry.toString(),
				StandardOpenOption.CREATE, StandardOpenOption.APPEND);
	}

	private ScheduledExecutorService startDbWaitSampler(Map<String, Long> waitCounts) {
		ScheduledExecutorService sampler = Executors.newSingleThreadScheduledExecutor();
		sampler.scheduleWithFixedDelay(() -> sampleDbWaitEvents(waitCounts), 0, 200, TimeUnit.MILLISECONDS);
		return sampler;
	}

	private void stopSampler(ScheduledExecutorService sampler) {
		sampler.shutdownNow();
		try {
			sampler.awaitTermination(1, TimeUnit.SECONDS);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	private void sampleDbWaitEvents(Map<String, Long> waitCounts) {
		try {
			jdbcTemplate.query(WAIT_EVENTS_SQL, rs -> {
				String waitEventType = rs.getString(1);
				String waitEvent = rs.getString(2);
				long count = rs.getLong(3);

				String label = (waitEventType == null && waitEvent == null)
						? "CPU/none"
						: (waitEventType != null ? waitEventType : "CPU/none")
								+ "/"
								+ (waitEvent != null ? waitEvent : "none");
				waitCounts.merge(label, count, Long::sum);
			});
		} catch (Exception ignored) {
			// Sampling should never disrupt the performance run or fail on shutdown.
		}
	}

	private String formatTopBottlenecks(Map<String, Long> waitCounts) {
		long totalSamples = waitCounts.values().stream().mapToLong(Long::longValue).sum();
		if (totalSamples == 0) {
			return "none";
		}

		return waitCounts.entrySet().stream()
				.sorted(Map.Entry.<String, Long>comparingByValue().reversed())
				.limit(2)
				.map(entry -> String.format(Locale.US, "%s (%.1f%%)",
						entry.getKey(), entry.getValue() * 100.0 / totalSamples))
				.collect(Collectors.joining(", "));
	}

}
