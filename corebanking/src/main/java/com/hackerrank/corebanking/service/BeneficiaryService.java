package com.hackerrank.corebanking.service;

import com.hackerrank.corebanking.model.Account;
import com.hackerrank.corebanking.model.Beneficiary;
import com.hackerrank.corebanking.repository.BeneficiaryRepository;
import com.hackerrank.corebanking.web.dto.BeneficiaryResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class BeneficiaryService {
    private final BeneficiaryRepository beneficiaries;
    private final AccountService accounts;

    public BeneficiaryService(BeneficiaryRepository beneficiaries, AccountService accounts) {
        this.beneficiaries = beneficiaries;
        this.accounts = accounts;
    }

    public BeneficiaryResponse createNewBeneficiary(Long payerAccountId, Long beneficiaryAccountId) {
        if (payerAccountId.equals(beneficiaryAccountId)) {
            throw new IllegalArgumentException("An account cannot be its own beneficiary.");
        }
        accounts.requireActive(payerAccountId);
        accounts.requireActive(beneficiaryAccountId);
        if (beneficiaries.existsByPayerAccountIdAndBeneficiaryAccountId(payerAccountId, beneficiaryAccountId)) {
            throw new IllegalArgumentException("That beneficiary has already been added.");
        }

        Beneficiary beneficiary = new Beneficiary();
        beneficiary.setPayerAccountId(payerAccountId);
        beneficiary.setBeneficiaryAccountId(beneficiaryAccountId);
        beneficiary.setDateCreated(Instant.now());
        return BeneficiaryResponse.from(beneficiaries.save(beneficiary));
    }

    @Transactional(readOnly = true)
    public List<BeneficiaryResponse> getAllBeneficiaries(Long payerAccountId) {
        return beneficiaries.findBeneficiariesByPayerAccountId(payerAccountId).stream()
                .map(BeneficiaryResponse::from)
                .toList();
    }

    public void deleteBeneficiaryById(Long beneficiaryId, Long payerAccountId) {
        Beneficiary beneficiary = beneficiaries.findById(beneficiaryId)
                .orElseThrow(() -> new ResourceNotFoundException("Beneficiary", beneficiaryId));
        if (!beneficiary.getPayerAccountId().equals(payerAccountId)) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "You can only remove your own beneficiaries.");
        }
        beneficiaries.delete(beneficiary);
    }

    @Transactional(readOnly = true)
    public List<Long> getAllBeneficiaryAccountIds(Long payerAccountId) {
        return beneficiaries.findBeneficiariesByPayerAccountId(payerAccountId).stream()
                .map(Beneficiary::getBeneficiaryAccountId)
                .toList();
    }

    @Transactional(readOnly = true)
    public boolean isBeneficiary(Long payerAccountId, Long beneficiaryAccountId) {
        return beneficiaries.existsByPayerAccountIdAndBeneficiaryAccountId(
                payerAccountId, beneficiaryAccountId);
    }

    @Transactional(readOnly = true)
    public Instant getAddedAt(Long payerAccountId, Long beneficiaryAccountId) {
        return beneficiaries.findByPayerAccountIdAndBeneficiaryAccountId(payerAccountId, beneficiaryAccountId)
                .map(Beneficiary::getDateCreated)
                .orElse(null);
    }
}
