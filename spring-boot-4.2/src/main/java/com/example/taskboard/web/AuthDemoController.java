package com.example.taskboard.web;

import com.example.taskboard.domain.UnauthorizedException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Demo sign-in for the tester suite: it issues an opaque bearer token and accepts it back.
 *
 * <p>There is no security dependency here and no protected resource — the point of these two
 * endpoints is a real token round trip a suite can chain: log in, capture the token, then send it
 * as {@code Authorization: Bearer …} on the following calls. Nothing else in the API reads that
 * header, so adding this cannot lock anyone out of the Task Board.
 *
 * <p>The token comes back twice on purpose: in the JSON body as {@code token}, and in the
 * {@code X-Auth-Token} response header, so a suite can capture it from either place. Both the
 * header and {@code Location} are exposed through {@code CorsConfig}; without
 * {@code Access-Control-Expose-Headers} the browser page could not read them.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthDemoController {

    /** Demo credentials, documented in the README. Not a security boundary. */
    private static final String DEMO_USER = "ana";
    private static final String DEMO_PASSWORD = "secret";

    /** Tokens live in memory: a restart invalidates them, which is the honest scope of a demo. */
    private static final Duration TOKEN_TTL = Duration.ofMinutes(15);

    private final Map<String, Instant> tokens = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    /** {@code POST /api/auth/token} — 200 with a fresh token, or 401 on unknown credentials. */
    @PostMapping("/token")
    public ResponseEntity<Map<String, Object>> issue(
            @RequestBody(required = false) Map<String, String> credentials) {
        String user = credentials == null ? "" : credentials.getOrDefault("username", "");
        String password = credentials == null ? "" : credentials.getOrDefault("password", "");
        if (!DEMO_USER.equals(user) || !DEMO_PASSWORD.equals(password)) {
            throw new UnauthorizedException("unknown credentials; use the demo user documented in the README");
        }

        purgeExpired();
        byte[] bytes = new byte[24];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokens.put(token, Instant.now().plus(TOKEN_TTL));

        return ResponseEntity.ok()
                .header("X-Auth-Token", token)
                .body(Map.of(
                        "token", token,
                        "tokenType", "Bearer",
                        "user", DEMO_USER,
                        "expiresIn", TOKEN_TTL.toSeconds()
                ));
    }

    /** {@code GET /api/auth/me} — 200 for a live token, 401 for anything else. */
    @GetMapping("/me")
    public Map<String, Object> me(
            @RequestHeader(name = "Authorization", required = false) String authorization) {
        String token = bearer(authorization);
        Instant expiresAt = token == null ? null : tokens.get(token);
        if (expiresAt == null || expiresAt.isBefore(Instant.now())) {
            throw new UnauthorizedException(
                    "send Authorization: Bearer <token> from POST /api/auth/token");
        }
        return Map.of(
                "user", DEMO_USER,
                "expiresIn", Duration.between(Instant.now(), expiresAt).toSeconds()
        );
    }

    /** {@code Bearer <token>} in any case → the token; anything else → null. */
    private static String bearer(String authorization) {
        if (authorization == null) {
            return null;
        }
        String value = authorization.trim();
        if (value.length() <= 7 || !value.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return null;
        }
        String token = value.substring(7).trim();
        return token.isEmpty() ? null : token;
    }

    private void purgeExpired() {
        Instant now = Instant.now();
        tokens.entrySet().removeIf(entry -> entry.getValue().isBefore(now));
    }
}
