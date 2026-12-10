package com.hackerrank.corebanking.controller;

import com.hackerrank.corebanking.model.Account;
import com.hackerrank.corebanking.service.CardService;
import com.hackerrank.corebanking.web.dto.CardResponse;
import com.hackerrank.corebanking.web.dto.CreateCardRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/core-banking/card")
public class CardController {
    private final CardService cardService;

    public CardController(CardService cardService) {
        this.cardService = cardService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CardResponse createNewCard(
            @Valid @RequestBody CreateCardRequest request,
            @AuthenticationPrincipal Account account) {
        requireOwner(request.accountId(), account);
        return cardService.createNewCard(request);
    }

    @GetMapping("/{cardNumber}")
    public CardResponse getCardByCardNumber(
            @PathVariable String cardNumber,
            @AuthenticationPrincipal Account account) {
        return cardService.getCardByCardNumber(cardNumber, account.getAccountId());
    }

    @GetMapping
    public List<CardResponse> getAllCards(
            @RequestParam(name = "accountId", required = false) Long accountId,
            @AuthenticationPrincipal Account account) {
        requireOwner(accountId == null ? account.getAccountId() : accountId, account);
        return cardService.getAllCards(account.getAccountId());
    }

    @DeleteMapping("/{cardNumber}")
    public CardResponse deleteCardByCardNumber(
            @PathVariable String cardNumber,
            @AuthenticationPrincipal Account account) {
        return cardService.deleteCardByCardNumber(cardNumber, account.getAccountId());
    }

    @PutMapping("/{cardNumber}")
    public CardResponse updatePin(
            @PathVariable String cardNumber,
            @RequestParam(name = "newPin") @Pattern(regexp = "\\d{4}") String newPin,
            @AuthenticationPrincipal Account account) {
        return cardService.updatePin(cardNumber, account.getAccountId(), newPin);
    }

    @PostMapping("/block/{cardNumber}")
    public CardResponse blockCard(
            @PathVariable String cardNumber,
            @AuthenticationPrincipal Account account) {
        return cardService.blockCard(cardNumber, account.getAccountId(), true);
    }

    @PostMapping("/unblock/{cardNumber}")
    public CardResponse unblockCard(
            @PathVariable String cardNumber,
            @AuthenticationPrincipal Account account) {
        return cardService.blockCard(cardNumber, account.getAccountId(), false);
    }

    private void requireOwner(Long requestedId, Account account) {
        if (!requestedId.equals(account.getAccountId())) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "You can only manage your own cards.");
        }
    }
}
