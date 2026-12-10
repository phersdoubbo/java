package com.hackerrank.corebanking.controller;

import com.hackerrank.corebanking.security.JwtUtils;
import com.hackerrank.corebanking.web.dto.AuthRequest;
import com.hackerrank.corebanking.web.dto.JwtToken;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/core-banking/auth")
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;

    public AuthController(AuthenticationManager authenticationManager, JwtUtils jwtUtils) {
        this.authenticationManager = authenticationManager;
        this.jwtUtils = jwtUtils;
    }

    @PostMapping("/signin")
    public ResponseEntity<JwtToken> authenticateUser(@Valid @RequestBody AuthRequest request) {
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(
                request.emailAddress().trim().toLowerCase(), request.password()));
        String token = jwtUtils.generateTokenFromUsername(request.emailAddress().trim().toLowerCase());
        return ResponseEntity.ok(new JwtToken("Bearer", token));
    }

    @PostMapping("/signout")
    public ResponseEntity<JwtToken> logoutUser() {
        return ResponseEntity.ok(new JwtToken("", ""));
    }
}
