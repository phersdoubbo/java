package com.hackerrank.corebanking.web.dto;

import com.hackerrank.corebanking.model.Frequency;
import com.hackerrank.corebanking.model.RecurringTransaction;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record RecurringTransactionResponse(
        Long id,
        Long fromAccountId,
        Long toAccountId,
        BigDecimal amount,
        LocalDate startDate,
        LocalDate endDate,
        LocalDate nextRunDate,
        Frequency frequency,
        boolean active,
        Instant createdAt) {

    public static RecurringTransactionResponse from(RecurringTransaction transaction) {
        return new RecurringTransactionResponse(
                transaction.getId(),
                transaction.getFromAccountId(),
                transaction.getToAccountId(),
                transaction.getAmount(),
                transaction.getStartDate(),
                transaction.getEndDate(),
                transaction.getNextRunDate(),
                transaction.getFrequency(),
                transaction.isActive(),
                transaction.getCreatedAt());
    }
}
