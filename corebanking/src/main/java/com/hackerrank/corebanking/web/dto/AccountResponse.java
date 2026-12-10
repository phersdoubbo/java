package com.hackerrank.corebanking.web.dto;

import com.hackerrank.corebanking.model.Account;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record AccountResponse(
        Long accountId,
        String firstName,
        String lastName,
        LocalDate dob,
        String gender,
        String address,
        String city,
        String emailAddress,
        BigDecimal balance,
        Instant dateCreated,
        Integer totalCards,
        Integer totalTransactions) {

    public static AccountResponse from(Account account) {
        return new AccountResponse(
                account.getAccountId(),
                account.getFirstName(),
                account.getLastName(),
                account.getDob(),
                account.getGender(),
                account.getAddress(),
                account.getCity(),
                account.getEmailAddress(),
                account.getBalance(),
                account.getDateCreated(),
                null,
                null);
    }

    public AccountResponse withActivityCounts(int cards, int transactions) {
        return new AccountResponse(accountId, firstName, lastName, dob, gender, address, city,
                emailAddress, balance, dateCreated, cards, transactions);
    }
}
