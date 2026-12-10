package com.hackerrank.corebanking.service;

import com.hackerrank.corebanking.model.Account;
import com.hackerrank.corebanking.model.Card;
import com.hackerrank.corebanking.repository.CardRepository;
import com.hackerrank.corebanking.web.dto.CardResponse;
import com.hackerrank.corebanking.web.dto.CreateCardRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.YearMonth;
import java.util.List;

@Service
@Transactional
public class CardService {
    private static final SecureRandom RANDOM = new SecureRandom();

    private final CardRepository cards;
    private final AccountService accounts;
    private final PasswordEncoder passwordEncoder;

    public CardService(CardRepository cards, AccountService accounts, PasswordEncoder passwordEncoder) {
        this.cards = cards;
        this.accounts = accounts;
        this.passwordEncoder = passwordEncoder;
    }

    public CardResponse createNewCard(CreateCardRequest request) {
        Account account = accounts.requireActive(request.accountId());
        if (account.isLocked()) {
            throw new IllegalArgumentException("Account is locked.");
        }
        if (request.virtualLimit() != null && request.virtualLimit().signum() < 0) {
            throw new IllegalArgumentException("Virtual card limit cannot be negative.");
        }
        if (request.txnAllowedCount() != null && request.txnAllowedCount() < -1) {
            throw new IllegalArgumentException("Transaction count must be -1 or greater.");
        }

        Card card = new Card();
        card.setCardNumber(generateCardNumber());
        card.setAccountId(account.getAccountId());
        card.setName(request.name().trim());
        card.setCardHolderName(request.cardHolderName().trim());
        card.setPinHash(passwordEncoder.encode(request.pin()));
        card.setCvvHash(passwordEncoder.encode(Integer.toString(RANDOM.nextInt(900) + 100)));
        card.setExpireMonth(String.format("%02d", YearMonth.now().getMonthValue()));
        card.setExpireYear(Integer.toString(YearMonth.now().getYear() + 5));
        card.setVirtual(request.virtual());
        card.setTxnAllowedCount(request.virtual() && request.txnAllowedCount() != null
                ? request.txnAllowedCount() : -1);
        card.setVirtualLimit(request.virtual() ? request.virtualLimit() : null);
        return CardResponse.from(cards.save(card));
    }

    @Transactional(readOnly = true)
    public CardResponse getCardByCardNumber(String cardNumber, Long accountId) {
        return CardResponse.from(requireCard(cardNumber, accountId));
    }

    @Transactional(readOnly = true)
    public List<CardResponse> getAllCards(Long accountId) {
        accounts.requireActive(accountId);
        return cards.findCardsByAccountId(accountId).stream().map(CardResponse::from).toList();
    }

    public CardResponse deleteCardByCardNumber(String cardNumber, Long accountId) {
        Card card = requireCard(cardNumber, accountId);
        cards.delete(card);
        return CardResponse.from(card);
    }

    public CardResponse updatePin(String cardNumber, Long accountId, String newPin) {
        if (newPin == null || !newPin.matches("\\d{4}")) {
            throw new IllegalArgumentException("PIN must contain exactly four digits.");
        }
        Card card = requireCard(cardNumber, accountId);
        card.setPinHash(passwordEncoder.encode(newPin));
        return CardResponse.from(card);
    }

    public CardResponse blockCard(String cardNumber, Long accountId, boolean block) {
        Card card = requireCard(cardNumber, accountId);
        card.setBlocked(block);
        return CardResponse.from(card);
    }

    public void processVirtualTransactionLimits(Card card, BigDecimal transactionAmount) {
        if (transactionAmount == null || transactionAmount.signum() <= 0) {
            throw new IllegalArgumentException("Transaction amount must be greater than zero.");
        }
        if (card.isBlocked()) {
            throw new IllegalArgumentException("Card is blocked.");
        }
        if (!card.isVirtual()) {
            return;
        }
        if (card.getTxnAllowedCount() == 0) {
            throw new IllegalArgumentException("Virtual card transaction count limit exceeded.");
        }
        BigDecimal limit = card.getVirtualLimit();
        if (limit != null && limit.compareTo(transactionAmount) < 0) {
            throw new IllegalArgumentException("Virtual card spending limit exceeded.");
        }
        if (card.getTxnAllowedCount() > 0) {
            card.setTxnAllowedCount(card.getTxnAllowedCount() - 1);
        }
        if (limit != null) {
            card.setVirtualLimit(limit.subtract(transactionAmount));
        }
        cards.save(card);
    }

    public void processTransaction(String cardNumber, Long accountId, BigDecimal transactionAmount) {
        processVirtualTransactionLimits(requireCard(cardNumber, accountId), transactionAmount);
    }

    private Card requireCard(String cardNumber, Long accountId) {
        return cards.findCardByCardNumberAndAccountId(cardNumber, accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Card", cardNumber));
    }

    private String generateCardNumber() {
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder number = new StringBuilder(16);
            for (int digit = 0; digit < 16; digit++) {
                number.append(RANDOM.nextInt(10));
            }
            if (!cards.existsByCardNumber(number.toString())) {
                return number.toString();
            }
        }
        throw new IllegalStateException("Unable to allocate a unique card number.");
    }
}
