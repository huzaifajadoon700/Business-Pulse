
package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.AuthResponse;
import com.businesspulse.demo.dto.LoginRequest;
import com.businesspulse.demo.dto.RegisterRequest;
import com.businesspulse.demo.entity.User;
import com.businesspulse.demo.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final ActivityLogService activityLogService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            ActivityLogService activityLogService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.activityLogService = activityLogService;
    }

    // Public signup is only for the very first account of a new installation
    public boolean isRegistrationOpen() {
        return userRepository.count() == 0;
    }

    // Register the first administrator. Synchronized so that two requests
    // cannot both see an empty user table.
    public synchronized AuthResponse register(RegisterRequest request) {

        if (!isRegistrationOpen()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Registration is closed. Ask an administrator to create your account."
            );
        }

        User user = new User();

        user.setFullName(request.getFullName());
        user.setEmail(request.getEmail().trim().toLowerCase());
        user.setPassword(
                passwordEncoder.encode(request.getPassword())
        );

        user.setRole("ADMIN");

        User savedUser = userRepository.save(user);

        activityLogService.logActivity(
                savedUser.getEmail(),
                "REGISTER",
                "USER",
                savedUser.getId(),
                "Registered the first administrator account"
        );

        String token = jwtService.generateToken(savedUser.getEmail());

        return new AuthResponse(
                token,
                savedUser.getId(),
                savedUser.getFullName(),
                savedUser.getEmail(),
                savedUser.getRole()
        );
    }

    // Login existing user
    public AuthResponse login(LoginRequest request) {

        User user = userRepository
                .findByEmailIgnoreCase(request.getEmail())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "Invalid email or password"
                        )
                );

        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPassword())) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid email or password"
            );
        }

        String token = jwtService.generateToken(user.getEmail());

        return new AuthResponse(
                token,
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole()
        );
    }
}
