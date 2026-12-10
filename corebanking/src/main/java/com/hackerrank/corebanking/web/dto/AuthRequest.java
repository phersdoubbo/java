package com.hackerrank.corebanking.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record AuthRequest(@NotBlank @Email String emailAddress, @NotBlank String password) {
}
