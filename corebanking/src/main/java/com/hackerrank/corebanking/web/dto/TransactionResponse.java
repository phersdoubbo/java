package com.hackerrank.corebanking.web.dto;

import com.hackerrank.corebanking.model.Transaction;

import java.math.BigDecimal;
import java.time.Instant;

public record TransactionResponse(
        Long transactionId,
        Long fromAccountId,
        String sourceCardNumber,
        Long toAccountId,
        BigDecimal transferAmount,
        Instant dateCreated) {

    public static TransactionResponse from(Transaction transaction) {
        return new TransactionResponse(
                transaction.getTransactionId(),
                transaction.getFromAccountId(),
                transaction.getSourceCardNumber(),
                transaction.getToAccountId(),
                transaction.getTransferAmount(),
                transaction.getDateCreated());
    }
}
