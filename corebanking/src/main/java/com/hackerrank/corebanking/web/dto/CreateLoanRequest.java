package com.hackerrank.corebanking.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreateLoanRequest(
        @NotNull @DecimalMin("1.00") @Digits(integer = 17, fraction = 2) BigDecimal amount) {
}
