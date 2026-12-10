package com.hackerrank.corebanking.web.dto;

import com.hackerrank.corebanking.model.Card;

import java.math.BigDecimal;
import java.time.Instant;

public record CardResponse(
        String cardNumber,
        Long accountId,
        String name,
        BigDecimal balance,
        boolean blocked,
        String expireMonth,
        String expireYear,
        String cardHolderName,
        boolean virtual,
        int txnAllowedCount,
        BigDecimal virtualLimit,
        Instant dateCreated) {

    public static CardResponse from(Card card) {
        return new CardResponse(
                card.getCardNumber(),
                card.getAccountId(),
                card.getName(),
                card.getBalance(),
                card.isBlocked(),
                card.getExpireMonth(),
                card.getExpireYear(),
                card.getCardHolderName(),
                card.isVirtual(),
                card.getTxnAllowedCount(),
                card.getVirtualLimit(),
                card.getDateCreated());
    }
}
