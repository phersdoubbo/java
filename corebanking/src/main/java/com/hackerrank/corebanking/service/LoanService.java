package com.hackerrank.corebanking.service;

import com.hackerrank.corebanking.model.Loan;
import com.hackerrank.corebanking.model.LoanStatus;
import com.hackerrank.corebanking.repository.LoanRepository;
import com.hackerrank.corebanking.web.dto.CreateLoanRequest;
import com.hackerrank.corebanking.web.dto.LoanResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class LoanService {
    private final LoanRepository loans;
    private final AccountService accounts;

    public LoanService(LoanRepository loans, AccountService accounts) {
        this.loans = loans;
        this.accounts = accounts;
    }

    public LoanResponse createLoan(Long accountId, CreateLoanRequest request) {
        accounts.requireActive(accountId);
        Loan loan = new Loan();
        loan.setAccountId(accountId);
        loan.setAmount(request.amount());
        return LoanResponse.from(loans.save(loan));
    }

    @Transactional(readOnly = true)
    public List<LoanResponse> getLoans(Long accountId) {
        return loans.findByAccountIdOrderByCreatedAtDesc(accountId).stream()
                .map(LoanResponse::from)
                .toList();
    }

    public LoanResponse acceptLoan(Long accountId, Long loanId) {
        return updateStatus(accountId, loanId, LoanStatus.ACCEPTED);
    }

    public LoanResponse rejectLoan(Long accountId, Long loanId) {
        return updateStatus(accountId, loanId, LoanStatus.REJECTED);
    }

    private LoanResponse updateStatus(Long accountId, Long loanId, LoanStatus status) {
        Loan loan = loans.findByLoanIdForUpdate(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan", loanId));
        if (!loan.getAccountId().equals(accountId)) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "You can only review your own loan requests.");
        }
        if (loan.getStatus() != LoanStatus.PENDING) {
            throw new IllegalArgumentException("Only pending loans can be reviewed.");
        }
        loan.setStatus(status);
        loan.setReviewedAt(Instant.now());
        return LoanResponse.from(loan);
    }
}
