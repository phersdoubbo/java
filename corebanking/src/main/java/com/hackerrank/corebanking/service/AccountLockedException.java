package com.hackerrank.corebanking.service;

public class AccountLockedException extends RuntimeException {
    public AccountLockedException(Long accountId) {
        super("Account is locked: " + accountId);
    }
}
