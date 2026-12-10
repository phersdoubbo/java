package com.hackerrank.corebanking.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateCardRequest(
        @NotNull Long accountId,
        @NotBlank @Size(max = 40) String name,
        @NotBlank @Size(max = 100) String cardHolderName,
        @NotBlank @Pattern(regexp = "\\d{4}") String pin,
        boolean virtual,
        Integer txnAllowedCount,
        BigDecimal virtualLimit) {
}
