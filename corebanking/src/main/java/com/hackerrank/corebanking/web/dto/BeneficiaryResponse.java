package com.hackerrank.corebanking.web.dto;

import com.hackerrank.corebanking.model.Beneficiary;

import java.time.Instant;

public record BeneficiaryResponse(Long id, Long payerAccountId, Long beneficiaryAccountId, Instant dateCreated) {
    public static BeneficiaryResponse from(Beneficiary beneficiary) {
        return new BeneficiaryResponse(
                beneficiary.getId(),
                beneficiary.getPayerAccountId(),
                beneficiary.getBeneficiaryAccountId(),
                beneficiary.getDateCreated());
    }
}
