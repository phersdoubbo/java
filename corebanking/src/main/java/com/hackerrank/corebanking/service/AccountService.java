package com.hackerrank.corebanking.service;

import com.hackerrank.corebanking.model.Account;
import com.hackerrank.corebanking.repository.AccountRepository;
import com.hackerrank.corebanking.web.dto.AccountResponse;
import com.hackerrank.corebanking.web.dto.CreateAccountRequest;
import com.hackerrank.corebanking.web.dto.UpdateAccountRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

@Service
@Transactional
public class AccountService {
    private final AccountRepository accounts;
    private final PasswordEncoder passwordEncoder;

    public AccountService(AccountRepository accounts, PasswordEncoder passwordEncoder) {
        this.accounts = accounts;
        this.passwordEncoder = passwordEncoder;
    }

    public AccountResponse createNewAccount(CreateAccountRequest request) {
        String email = normalizeEmail(request.emailAddress());
        if (accounts.existsByEmailAddressIgnoreCase(email)) {
            throw new IllegalArgumentException("An account already exists for that email address.");
        }

        Account account = new Account();
        account.setFirstName(request.firstName().trim());
        account.setLastName(request.lastName().trim());
        account.setDob(request.dob());
        account.setGender(request.gender());
        account.setAddress(request.address());
        account.setCity(request.city());
        account.setEmailAddress(email);
        account.setPassword(passwordEncoder.encode(request.password()));
        account.setBalance(java.math.BigDecimal.ZERO);
        return AccountResponse.from(accounts.save(account));
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccountByAccountId(Long accountId) {
        return AccountResponse.from(requireActive(accountId));
    }

    @Transactional(readOnly = true)
    public Account getAccountByEmailAddress(String emailAddress) {
        return accounts.findByEmailAddressIgnoreCase(normalizeEmail(emailAddress))
                .filter(account -> !account.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Account", emailAddress));
    }

    public AccountResponse updateAccountByAccountId(Long accountId, UpdateAccountRequest request) {
        Account existing = requireActive(accountId);
        String email = normalizeEmail(request.emailAddress());
        accounts.findByEmailAddressIgnoreCase(email)
                .filter(account -> !account.getAccountId().equals(accountId))
                .ifPresent(account -> {
                    throw new IllegalArgumentException("An account already exists for that email address.");
                });
        existing.setFirstName(request.firstName().trim());
        existing.setLastName(request.lastName().trim());
        existing.setEmailAddress(email);
        existing.setAddress(request.address());
        existing.setCity(request.city());
        return AccountResponse.from(existing);
    }

    public AccountResponse deleteAccountByAccountId(Long accountId) {
        Account account = requireActive(accountId);
        account.setDeleted(true);
        account.setDeletedAt(Instant.now());
        return AccountResponse.from(account);
    }

    @Transactional(readOnly = true)
    public Account requireActive(Long accountId) {
        return accounts.findById(accountId)
                .filter(account -> !account.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Account", accountId));
    }

    public Account requireActiveForUpdate(Long accountId) {
        Account account = accounts.findByIdForUpdate(accountId)
                .filter(value -> !value.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Account", accountId));
        if (account.isLocked()) {
            throw new AccountLockedException(accountId);
        }
        return account;
    }

    private String normalizeEmail(String emailAddress) {
        return emailAddress.trim().toLowerCase(Locale.ROOT);
    }
}
