package com.hackerrank.corebanking.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateAccountRequest(
        @NotBlank @Size(max = 80) String firstName,
        @NotBlank @Size(max = 80) String lastName,
        LocalDate dob,
        @Size(max = 40) String gender,
        @Size(max = 200) String address,
        @Size(max = 100) String city,
        @NotBlank @Email @Size(max = 254) String emailAddress,
        @NotBlank @Size(min = 8, max = 72) String password) {
}
