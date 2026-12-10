package com.hackerrank.corebanking.controller;

import com.hackerrank.corebanking.model.Account;
import com.hackerrank.corebanking.service.AccountService;
import com.hackerrank.corebanking.service.CardService;
import com.hackerrank.corebanking.service.TransactionService;
import com.hackerrank.corebanking.web.dto.AccountResponse;
import com.hackerrank.corebanking.web.dto.CreateAccountRequest;
import com.hackerrank.corebanking.web.dto.UpdateAccountRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/core-banking/account")
public class AccountController {
    private final AccountService accountService;
    private final CardService cardService;
    private final TransactionService transactionService;

    public AccountController(
            AccountService accountService,
            CardService cardService,
            TransactionService transactionService) {
        this.accountService = accountService;
        this.cardService = cardService;
        this.transactionService = transactionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse createNewAccount(@Valid @RequestBody CreateAccountRequest request) {
        return accountService.createNewAccount(request);
    }

    @GetMapping("/{accountId}")
    public AccountResponse getAccountByAccountId(
            @PathVariable Long accountId,
            @AuthenticationPrincipal Account currentAccount) {
        requireOwner(accountId, currentAccount);
        return accountService.getAccountByAccountId(accountId);
    }

    @GetMapping
    public AccountResponse getAccount(@AuthenticationPrincipal Account currentAccount) {
        AccountResponse account = accountService.getAccountByAccountId(currentAccount.getAccountId());
        int cards = cardService.getAllCards(currentAccount.getAccountId()).size();
        int transactions = transactionService.totalTransactions(currentAccount.getAccountId()).size();
        return account.withActivityCounts(cards, transactions);
    }

    @PutMapping("/{accountId}")
    public AccountResponse updateAccountByAccountId(
            @PathVariable Long accountId,
            @Valid @RequestBody UpdateAccountRequest request,
            @AuthenticationPrincipal Account currentAccount) {
        requireOwner(accountId, currentAccount);
        return accountService.updateAccountByAccountId(accountId, request);
    }

    @DeleteMapping("/{accountId}")
    public AccountResponse deleteAccountByAccountId(
            @PathVariable Long accountId,
            @AuthenticationPrincipal Account currentAccount) {
        requireOwner(accountId, currentAccount);
        return accountService.deleteAccountByAccountId(accountId);
    }

    private void requireOwner(Long accountId, Account currentAccount) {
        if (!accountId.equals(currentAccount.getAccountId())) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "You can only access your own account.");
        }
    }
}
