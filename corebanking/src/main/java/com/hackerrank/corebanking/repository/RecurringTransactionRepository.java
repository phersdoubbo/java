package com.hackerrank.corebanking.repository;

import com.hackerrank.corebanking.model.RecurringTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface RecurringTransactionRepository extends JpaRepository<RecurringTransaction, Long> {
    List<RecurringTransaction> findByAccountIdOrderByCreatedAtDesc(Long accountId);

    List<RecurringTransaction> findByActiveTrueAndNextRunDateLessThanEqual(LocalDate date);

    List<RecurringTransaction> findByAccountIdAndActiveTrue(Long accountId);
}
