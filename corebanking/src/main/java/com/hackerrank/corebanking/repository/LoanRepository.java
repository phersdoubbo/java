package com.hackerrank.corebanking.repository;

import com.hackerrank.corebanking.model.Loan;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface LoanRepository extends JpaRepository<Loan, Long> {
    List<Loan> findByAccountIdOrderByCreatedAtDesc(Long accountId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from Loan l where l.loanId = :loanId")
    java.util.Optional<Loan> findByLoanIdForUpdate(@Param("loanId") Long loanId);
}
