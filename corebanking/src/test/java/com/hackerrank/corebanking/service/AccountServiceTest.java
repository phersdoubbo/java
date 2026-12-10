package com.hackerrank.corebanking.service;

import com.hackerrank.corebanking.model.Account;
import com.hackerrank.corebanking.security.JwtUtils;
import com.hackerrank.corebanking.web.dto.AccountResponse;
import com.hackerrank.corebanking.web.dto.CreateAccountRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class AccountServiceTest {
    @Autowired
    private AccountService accountService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtils jwtUtils;

    @Test
    void createsAccountWithEncodedPasswordAndZeroBalance() {
        String email = "test-" + UUID.randomUUID() + "@example.test";
        AccountResponse created = accountService.createNewAccount(request(email));
        Account stored = accountService.getAccountByEmailAddress(email);

        assertEquals(0, created.balance().signum());
        assertTrue(passwordEncoder.matches("strong-password", stored.getPassword()));
        assertNotEquals("strong-password", stored.getPassword());
    }

    @Test
    void rejectsDuplicateEmailIgnoringCase() {
        String email = "duplicate-" + UUID.randomUUID() + "@example.test";
        accountService.createNewAccount(request(email));

        assertThrows(IllegalArgumentException.class,
                () -> accountService.createNewAccount(request(email.toUpperCase())));
    }

    @Test
    void createsAndReadsSignedBearerToken() {
        String token = jwtUtils.generateTokenFromUsername("person@example.test");
        assertEquals("person@example.test", jwtUtils.getUsernameFromJwtToken(token));
        assertThrows(IllegalArgumentException.class,
                () -> jwtUtils.getUsernameFromJwtToken(token.substring(0, token.length() - 2) + "xx"));
    }

    private CreateAccountRequest request(String email) {
        return new CreateAccountRequest(
                "Test", "Person", null, null, null, null, email, "strong-password");
    }
}
