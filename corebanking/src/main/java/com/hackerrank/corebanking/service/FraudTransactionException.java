package com.hackerrank.corebanking.service;

public class FraudTransactionException extends RuntimeException {
    public FraudTransactionException(String message) {
        super(message);
    }
}
