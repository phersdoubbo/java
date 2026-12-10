package com.hackerrank.corebanking.repository;

import com.hackerrank.corebanking.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    List<Transaction> findTransactionByFromAccountId(Long fromAccountId);

    List<Transaction> findByFromAccountIdOrderByDateCreatedDesc(Long fromAccountId);

    List<Transaction> findByFromAccountIdAndDateCreatedAfter(Long fromAccountId, Instant dateCreated);

    long countByFromAccountIdAndDateCreatedAfter(Long fromAccountId, Instant dateCreated);

    @Query("""
            select t from Transaction t
            where (t.fromAccountId = :accountId or t.toAccountId = :accountId)
              and t.dateCreated >= :from and t.dateCreated < :to
            order by t.dateCreated desc
            """)
    List<Transaction> findHistory(
            @Param("accountId") Long accountId,
            @Param("from") Instant from,
            @Param("to") Instant to);
}
