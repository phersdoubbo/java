package com.hackerrank.corebanking.repository;

import com.hackerrank.corebanking.model.Beneficiary;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BeneficiaryRepository extends JpaRepository<Beneficiary, Long> {
    List<Beneficiary> findBeneficiariesByPayerAccountId(Long payerAccountId);

    Optional<Beneficiary> findByPayerAccountIdAndBeneficiaryAccountId(
            Long payerAccountId, Long beneficiaryAccountId);

    boolean existsByPayerAccountIdAndBeneficiaryAccountId(Long payerAccountId, Long beneficiaryAccountId);
}
