package com.hackerrank.corebanking.config;

import com.hackerrank.corebanking.service.RecurringTransactionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class RecurringTransferScheduler {
    private static final Logger log = LoggerFactory.getLogger(RecurringTransferScheduler.class);

    private final RecurringTransactionService recurringTransactions;

    public RecurringTransferScheduler(
            RecurringTransactionService recurringTransactions,
            @Value("${corebanking.recurring.process-delay-ms:60000}") long delay) {
        this.recurringTransactions = recurringTransactions;
        if (delay < 1000) {
            throw new IllegalArgumentException("Recurring transfer scheduler delay must be at least one second.");
        }
    }

    @Scheduled(fixedDelayString = "${corebanking.recurring.process-delay-ms:60000}")
    public void processDueTransfers() {
        LocalDate today = LocalDate.now();
        for (Long recurringId : recurringTransactions.getDueRecurringTransactionIds(today)) {
            try {
                recurringTransactions.processDueRecurringTransaction(recurringId, today);
            } catch (RuntimeException exception) {
                log.warn("Recurring transfer {} was not processed: {}", recurringId, exception.getMessage());
            }
        }
    }
}
