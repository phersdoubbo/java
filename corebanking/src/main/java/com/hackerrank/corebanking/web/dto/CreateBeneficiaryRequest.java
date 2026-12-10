package com.hackerrank.corebanking.web.dto;

import jakarta.validation.constraints.NotNull;

public record CreateBeneficiaryRequest(@NotNull Long beneficiaryAccountId) {
}
