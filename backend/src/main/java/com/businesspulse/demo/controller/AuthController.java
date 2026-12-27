
package com.businesspulse.demo.controller;

import com.businesspulse.demo.dto.AuthResponse;
import com.businesspulse.demo.dto.LoginRequest;
import com.businesspulse.demo.dto.RegisterRequest;
import com.businesspulse.demo.service.AuthService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    // Tells the sign-in page whether the first account still has to be made
    @GetMapping("/registration-open")
    public Map<String, Boolean> registrationOpen() {
        return Map.of("open", authService.isRegistrationOpen());
    }

    // Registration
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request) {

        AuthResponse response = authService.register(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Login
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request) {

        AuthResponse response = authService.login(request);

        return ResponseEntity.ok(response);
    }
}
