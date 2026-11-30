package com.bank.transactionsystem.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class TransactionLogger {

	private static final Logger log = LoggerFactory.getLogger(TransactionLogger.class);
	private static final String LOG_FORMAT =
			"TXN | txnId={} | op={} | account={} | result={} | durationMs={} | errorCategory={}";

	public void success(String transactionId, String operation, Long accountId, long durationMs) {
		log.info("TXN | txnId={} | op={} | account={} | result=SUCCESS | durationMs={} | errorCategory=NONE",
				transactionId, operation, accountId, durationMs);
	}

	public void failure(
			String transactionId,
			String operation,
			Long accountId,
			String result,
			long durationMs,
			String errorCategory) {
		if ("REJECTED".equals(result)) {
			log.warn(LOG_FORMAT, transactionId, operation, accountId, result, durationMs, errorCategory);
		} else {
			log.error(LOG_FORMAT, transactionId, operation, accountId, result, durationMs, errorCategory);
		}
	}

}
