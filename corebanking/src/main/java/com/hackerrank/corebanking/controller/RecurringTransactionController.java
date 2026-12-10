package com.hackerrank.corebanking.controller;

import com.hackerrank.corebanking.model.Account;
import com.hackerrank.corebanking.model.Frequency;
import com.hackerrank.corebanking.service.RecurringTransactionService;
import com.hackerrank.corebanking.web.dto.CreateRecurringTransactionRequest;
import com.hackerrank.corebanking.web.dto.RecurringTransactionResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/core-banking/recurring-transactions")
public class RecurringTransactionController {
    private final RecurringTransactionService recurringTransactions;

    public RecurringTransactionController(RecurringTransactionService recurringTransactions) {
        this.recurringTransactions = recurringTransactions;
    }

    @GetMapping
    public List<RecurringTransactionResponse> getAllRecurringTransactions(
            @AuthenticationPrincipal Account account) {
        return recurringTransactions.getAllRecurringTransactions(account.getAccountId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RecurringTransactionResponse createRecurringTransaction(
            @RequestParam Long fromAccountId,
            @RequestParam Long toAccountId,
            @RequestParam BigDecimal amount,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam Frequency frequency,
            @AuthenticationPrincipal Account account) {
        return recurringTransactions.createRecurringTransaction(
                account.getAccountId(),
                new CreateRecurringTransactionRequest(
                        fromAccountId, toAccountId, amount, startDate, endDate, frequency));
    }

    @DeleteMapping("/{recurringId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelRecurringTransaction(
            @PathVariable Long recurringId,
            @AuthenticationPrincipal Account account) {
        recurringTransactions.cancelRecurringTransaction(account.getAccountId(), recurringId);
    }
}
