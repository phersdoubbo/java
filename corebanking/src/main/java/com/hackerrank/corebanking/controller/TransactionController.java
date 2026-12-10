package com.hackerrank.corebanking.controller;

import com.hackerrank.corebanking.model.Account;
import com.hackerrank.corebanking.service.TransactionService;
import com.hackerrank.corebanking.web.dto.TransactionResponse;
import com.hackerrank.corebanking.web.dto.TransferRequest;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/core-banking/transaction")
public class TransactionController {
    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse sendMoney(
            @Valid @RequestBody TransferRequest request,
            @AuthenticationPrincipal Account account) {
        if (!account.getAccountId().equals(request.fromAccountId())) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Transfers can only be sent from your own account.");
        }
        return transactionService.sendMoney(request);
    }

    @GetMapping("/transactionHistory")
    public List<TransactionResponse> transactionHistory(
            @RequestParam Long accountId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @AuthenticationPrincipal Account account) {
        if (!account.getAccountId().equals(accountId)) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "You can only view your own transaction history.");
        }
        return transactionService.transactionHistory(accountId, fromDate, toDate);
    }

    @GetMapping("/pattern/{accountId}")
    public String analyzeTransactionPattern(
            @PathVariable Long accountId,
            @AuthenticationPrincipal Account account) {
        if (!account.getAccountId().equals(accountId)) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "You can only view your own transaction patterns.");
        }
        return transactionService.analyzeTransactionPattern(accountId);
    }
}
