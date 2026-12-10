package com.hackerrank.corebanking.service;

import com.hackerrank.corebanking.model.Account;
import com.hackerrank.corebanking.model.Transaction;
import com.hackerrank.corebanking.repository.AccountRepository;
import com.hackerrank.corebanking.repository.TransactionRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;

@Service
public class FraudDetectionService {
    private static final BigDecimal REVIEW_AMOUNT = new BigDecimal("10000.00");
    private static final long MAX_RECENT_TRANSACTIONS = 10;

    private final TransactionRepository transactions;
    private final AccountRepository accounts;

    public FraudDetectionService(TransactionRepository transactions, AccountRepository accounts) {
        this.transactions = transactions;
        this.accounts = accounts;
    }

    public Boolean isFrequentTransaction(Long accountId) {
        return transactions.countByFromAccountIdAndDateCreatedAfter(
                accountId, Instant.now().minusSeconds(60)) >= MAX_RECENT_TRANSACTIONS;
    }

    public Boolean isSuspiciousMerchant(Long accountId) {
        return accounts.findById(accountId)
                .filter(account -> !account.isDeleted() && !account.isLocked())
                .isEmpty();
    }

    public Boolean isSuspiciousTransaction(Transaction transaction) {
        return transaction == null
                || transaction.getTransferAmount() == null
                || transaction.getTransferAmount().signum() <= 0
                || transaction.getTransferAmount().compareTo(REVIEW_AMOUNT) > 0;
    }

    public Account getAccount(Long accountId) {
        return accounts.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account", accountId));
    }
}
