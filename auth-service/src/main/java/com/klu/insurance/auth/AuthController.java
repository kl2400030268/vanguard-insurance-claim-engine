package com.klu.insurance.auth;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final JwtService jwtService;
    private final String authUsername;
    private final String authPassword;

    public AuthController(JwtService jwtService, @Value("${app.auth.username}") String authUsername, @Value("${app.auth.password}") String authPassword) {
        this.jwtService = jwtService;
        this.authUsername = authUsername;
        this.authPassword = authPassword;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        if (authUsername.equals(request.username()) && authPassword.equals(request.password())) {
            return ResponseEntity.ok(Map.of(
                    "token", jwtService.createToken(authUsername, "CUSTOMER"),
                    "username", authUsername,
                    "role", "CUSTOMER"));
        }
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "Invalid username or password"));
    }
}

