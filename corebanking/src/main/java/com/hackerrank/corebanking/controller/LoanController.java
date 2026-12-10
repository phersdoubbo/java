package com.hackerrank.corebanking.controller;

import com.hackerrank.corebanking.model.Account;
import com.hackerrank.corebanking.service.LoanService;
import com.hackerrank.corebanking.web.dto.CreateLoanRequest;
import com.hackerrank.corebanking.web.dto.LoanResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/loans")
public class LoanController {
    private final LoanService loanService;

    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LoanResponse createLoan(
            @Valid @RequestBody CreateLoanRequest request,
            @AuthenticationPrincipal Account account) {
        return loanService.createLoan(account.getAccountId(), request);
    }

    @GetMapping
    public List<LoanResponse> getLoans(@AuthenticationPrincipal Account account) {
        return loanService.getLoans(account.getAccountId());
    }

    @PostMapping("/accept/{loanId}")
    public LoanResponse acceptLoan(
            @PathVariable Long loanId,
            @AuthenticationPrincipal Account account) {
        return loanService.acceptLoan(account.getAccountId(), loanId);
    }

    @PostMapping("/reject/{loanId}")
    public LoanResponse rejectLoan(
            @PathVariable Long loanId,
            @AuthenticationPrincipal Account account) {
        return loanService.rejectLoan(account.getAccountId(), loanId);
    }
}
