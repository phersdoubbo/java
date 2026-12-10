package com.hackerrank.corebanking.service;

import com.hackerrank.corebanking.model.Account;
import com.hackerrank.corebanking.model.Transaction;
import com.hackerrank.corebanking.repository.AccountRepository;
import com.hackerrank.corebanking.repository.TransactionRepository;
import com.hackerrank.corebanking.web.dto.TransactionResponse;
import com.hackerrank.corebanking.web.dto.TransferRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

@Service
@Transactional
public class TransactionService {
    private static final BigDecimal NEW_BENEFICIARY_LIMIT = new BigDecimal("5000.00");
    private static final long BENEFICIARY_AGE_SECONDS = 5 * 60;

    private final TransactionRepository transactions;
    private final AccountRepository accountRepository;
    private final AccountService accounts;
    private final CardService cards;
    private final BeneficiaryService beneficiaries;
    private final FraudDetectionService fraudDetection;

    public TransactionService(
            TransactionRepository transactions,
            AccountRepository accountRepository,
            AccountService accounts,
            CardService cards,
            BeneficiaryService beneficiaries,
            FraudDetectionService fraudDetection) {
        this.transactions = transactions;
        this.accountRepository = accountRepository;
        this.accounts = accounts;
        this.cards = cards;
        this.beneficiaries = beneficiaries;
        this.fraudDetection = fraudDetection;
    }

    public TransactionResponse sendMoney(TransferRequest request) {
        Long fromId = request.fromAccountId();
        Long toId = request.toAccountId();
        BigDecimal amount = request.transferAmount();

        if (fromId.equals(toId)) {
            throw new IllegalArgumentException("Source and destination accounts must be different.");
        }
        if (amount == null || amount.signum() <= 0 || amount.scale() > 2) {
            throw new IllegalArgumentException("Transfer amount must be positive with at most two decimal places.");
        }
        if (fraudDetection.isFrequentTransaction(fromId)) {
            throw new FraudTransactionException("Too many transfers were attempted in the last minute.");
        }

        Account first = accounts.requireActiveForUpdate(Math.min(fromId, toId));
        Account second = accounts.requireActiveForUpdate(Math.max(fromId, toId));
        Account sender = fromId.equals(first.getAccountId()) ? first : second;
        Account recipient = toId.equals(first.getAccountId()) ? first : second;
        if (fraudDetection.isSuspiciousMerchant(toId)) {
            throw new FraudTransactionException("The destination account is unavailable.");
        }

        Instant beneficiaryAddedAt = beneficiaries.getAddedAt(fromId, toId);
        if (beneficiaryAddedAt == null) {
            throw new IllegalArgumentException("Add the destination as a beneficiary before transferring.");
        }
        if (beneficiaryAddedAt.isAfter(Instant.now().minusSeconds(BENEFICIARY_AGE_SECONDS))
                && amount.compareTo(NEW_BENEFICIARY_LIMIT) > 0) {
            throw new FraudTransactionException(
                    "Transfers over 5000.00 require the beneficiary to be added for at least five minutes.");
        }

        Transaction candidate = new Transaction();
        candidate.setFromAccountId(fromId);
        candidate.setToAccountId(toId);
        candidate.setTransferAmount(amount);
        candidate.setSourceCardNumber(request.sourceCardNumber());
        if (fraudDetection.isSuspiciousTransaction(candidate)) {
            throw new FraudTransactionException("Transfer requires review because the amount exceeds the demo limit.");
        }
        if (request.sourceCardNumber() != null && !request.sourceCardNumber().isBlank()) {
            cards.processTransaction(request.sourceCardNumber(), fromId, amount);
        }
        if (sender.getBalance().compareTo(amount) < 0) {
            throw new IllegalArgumentException("Insufficient funds.");
        }

        sender.setBalance(sender.getBalance().subtract(amount));
        recipient.setBalance(recipient.getBalance().add(amount));
        accountRepository.save(sender);
        accountRepository.save(recipient);
        return TransactionResponse.from(transactions.save(candidate));
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> totalTransactions(Long accountId) {
        accounts.requireActive(accountId);
        return transactions.findTransactionByFromAccountId(accountId).stream()
                .map(TransactionResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> transactionHistory(Long accountId, LocalDate from, LocalDate to) {
        if (from == null || to == null || to.isBefore(from)) {
            throw new IllegalArgumentException("A valid inclusive date range is required.");
        }
        accounts.requireActive(accountId);
        Instant start = from.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant end = to.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        return transactions.findHistory(accountId, start, end).stream()
                .map(TransactionResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public String analyzeTransactionPattern(Long accountId) {
        accounts.requireActive(accountId);
        List<Transaction> recent = transactions.findByFromAccountIdAndDateCreatedAfter(
                accountId, Instant.now().minusSeconds(7 * 24 * 60 * 60));
        if (recent.isEmpty()) {
            return "INACTIVE";
        }
        if (recent.size() >= 5) {
            return "FREQUENT";
        }
        if (recent.size() >= 2) {
            return "MODERATE";
        }
        return "LOW_ACTIVITY";
    }
}
