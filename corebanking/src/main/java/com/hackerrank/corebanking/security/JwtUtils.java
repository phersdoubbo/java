package com.hackerrank.corebanking.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class JwtUtils {
    private static final String HEADER = encode("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
    private static final Pattern SUBJECT = Pattern.compile("\"sub\":\"([^\"\\\\]+)\"");
    private static final Pattern EXPIRATION = Pattern.compile("\"exp\":(\\d+)");

    private final byte[] secret;
    private final long expirationMs;

    public JwtUtils(
            @Value("${corebanking.jwt.secret}") String secret,
            @Value("${corebanking.jwt.expiration-ms}") long expirationMs) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        if (this.secret.length < 32) {
            throw new IllegalArgumentException("The JWT secret must be at least 32 bytes.");
        }
        this.expirationMs = expirationMs;
    }

    public String generateTokenFromUsername(String username) {
        long expiresAt = Instant.now().toEpochMilli() + expirationMs;
        String payload = "{\"sub\":\"" + escapeJson(username) + "\",\"exp\":" + expiresAt + "}";
        String unsigned = HEADER + "." + encode(payload);
        return unsigned + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(sign(unsigned));
    }

    public String getUsernameFromJwtToken(String token) {
        String[] parts = token.split("\\.", -1);
        if (parts.length != 3) {
            throw new IllegalArgumentException("Malformed bearer token.");
        }
        String unsigned = parts[0] + "." + parts[1];
        byte[] suppliedSignature;
        try {
            suppliedSignature = Base64.getUrlDecoder().decode(parts[2]);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Malformed bearer token.");
        }
        if (!MessageDigest.isEqual(sign(unsigned), suppliedSignature)) {
            throw new IllegalArgumentException("Invalid bearer token.");
        }

        String payload;
        try {
            payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Malformed bearer token.");
        }
        String subject = capture(SUBJECT, payload);
        long expiresAt = Long.parseLong(capture(EXPIRATION, payload));
        if (Instant.now().toEpochMilli() >= expiresAt) {
            throw new IllegalArgumentException("Bearer token has expired.");
        }
        return subject;
    }

    private byte[] sign(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to sign bearer token.", ex);
        }
    }

    private static String encode(String value) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String capture(Pattern pattern, String value) {
        Matcher matcher = pattern.matcher(value);
        if (!matcher.find()) {
            throw new IllegalArgumentException("Malformed bearer token claims.");
        }
        return matcher.group(1);
    }
}
