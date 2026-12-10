package com.hackerrank.corebanking.service;

import com.hackerrank.corebanking.model.Frequency;
import com.hackerrank.corebanking.model.RecurringTransaction;
import com.hackerrank.corebanking.repository.RecurringTransactionRepository;
import com.hackerrank.corebanking.web.dto.CreateRecurringTransactionRequest;
import com.hackerrank.corebanking.web.dto.RecurringTransactionResponse;
import com.hackerrank.corebanking.web.dto.TransferRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class RecurringTransactionService {
    private final RecurringTransactionRepository recurringTransactions;
    private final AccountService accounts;
    private final BeneficiaryService beneficiaries;
    private final TransactionService transactions;

    public RecurringTransactionService(
            RecurringTransactionRepository recurringTransactions,
            AccountService accounts,
            BeneficiaryService beneficiaries,
            TransactionService transactions) {
        this.recurringTransactions = recurringTransactions;
        this.accounts = accounts;
        this.beneficiaries = beneficiaries;
        this.transactions = transactions;
    }

    public RecurringTransactionResponse createRecurringTransaction(
            Long ownerAccountId,
            CreateRecurringTransactionRequest request) {
        if (!ownerAccountId.equals(request.fromAccountId())) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Recurring transfers must use your own account as the source.");
        }
        if (request.fromAccountId().equals(request.toAccountId())) {
            throw new IllegalArgumentException("Source and destination accounts must be different.");
        }
        if (request.endDate().isBefore(request.startDate())) {
            throw new IllegalArgumentException("End date must be on or after the start date.");
        }
        if (request.endDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("End date must not be in the past.");
        }
        accounts.requireActive(request.fromAccountId());
        accounts.requireActive(request.toAccountId());
        if (!beneficiaries.isBeneficiary(request.fromAccountId(), request.toAccountId())) {
            throw new IllegalArgumentException("Add the destination as a beneficiary first.");
        }

        RecurringTransaction transaction = new RecurringTransaction();
        transaction.setAccountId(ownerAccountId);
        transaction.setFromAccountId(request.fromAccountId());
        transaction.setToAccountId(request.toAccountId());
        transaction.setAmount(request.amount());
        transaction.setStartDate(request.startDate());
        transaction.setEndDate(request.endDate());
        transaction.setNextRunDate(request.startDate());
        transaction.setFrequency(request.frequency());
        return RecurringTransactionResponse.from(recurringTransactions.save(transaction));
    }

    @Transactional(readOnly = true)
    public List<RecurringTransactionResponse> getAllRecurringTransactions(Long accountId) {
        return recurringTransactions.findByAccountIdOrderByCreatedAtDesc(accountId).stream()
                .map(RecurringTransactionResponse::from)
                .toList();
    }

    public void cancelRecurringTransaction(Long accountId, Long recurringId) {
        RecurringTransaction transaction = recurringTransactions.findById(recurringId)
                .orElseThrow(() -> new ResourceNotFoundException("Recurring transaction", recurringId));
        if (!transaction.getAccountId().equals(accountId)) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "You can only cancel your own recurring transfers.");
        }
        transaction.setActive(false);
    }

    @Transactional(readOnly = true)
    public List<Long> getDueRecurringTransactionIds(LocalDate date) {
        return recurringTransactions.findByActiveTrueAndNextRunDateLessThanEqual(date).stream()
                .map(RecurringTransaction::getId)
                .toList();
    }

    public void processDueRecurringTransaction(Long recurringId, LocalDate today) {
        RecurringTransaction recurring = recurringTransactions.findById(recurringId)
                .orElseThrow(() -> new ResourceNotFoundException("Recurring transaction", recurringId));
        if (!recurring.isActive() || recurring.getNextRunDate().isAfter(today)) {
            return;
        }
        transactions.sendMoney(new TransferRequest(
                recurring.getFromAccountId(),
                recurring.getToAccountId(),
                null,
                recurring.getAmount()));
        LocalDate nextRun = nextDate(recurring.getNextRunDate(), recurring.getFrequency());
        if (nextRun.isAfter(recurring.getEndDate())) {
            recurring.setActive(false);
        } else {
            recurring.setNextRunDate(nextRun);
        }
    }

    private LocalDate nextDate(LocalDate date, Frequency frequency) {
        return switch (frequency) {
            case DAILY -> date.plusDays(1);
            case WEEKLY -> date.plusWeeks(1);
            case MONTHLY -> date.plusMonths(1);
        };
    }
}
