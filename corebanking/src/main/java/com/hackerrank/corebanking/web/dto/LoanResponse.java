package com.hackerrank.corebanking.web.dto;

import com.hackerrank.corebanking.model.Loan;
import com.hackerrank.corebanking.model.LoanStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record LoanResponse(
        Long loanId,
        Long accountId,
        BigDecimal amount,
        LoanStatus status,
        Instant createdAt,
        Instant reviewedAt) {
    public static LoanResponse from(Loan loan) {
        return new LoanResponse(
                loan.getLoanId(),
                loan.getAccountId(),
                loan.getAmount(),
                loan.getStatus(),
                loan.getCreatedAt(),
                loan.getReviewedAt());
    }
}
