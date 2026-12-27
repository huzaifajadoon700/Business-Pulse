package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.RegisterRequest;
import com.businesspulse.demo.entity.User;
import com.businesspulse.demo.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private ActivityLogService activityLogService;

    @InjectMocks
    private AuthService authService;

    private RegisterRequest request() {
        RegisterRequest request = new RegisterRequest();
        request.setFullName("Ali Khan");
        request.setEmail("Ali@Example.com");
        request.setPassword("password1");
        return request;
    }

    @Test
    void firstAccountBecomesAdmin() {
        when(userRepository.count()).thenReturn(0L);
        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        authService.register(request());

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertEquals("ADMIN", saved.getValue().getRole());
        assertEquals("ali@example.com", saved.getValue().getEmail());
    }

    @Test
    void registrationIsClosedOnceAnAccountExists() {
        when(userRepository.count()).thenReturn(1L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.register(request()));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(userRepository, never()).save(any(User.class));
    }
}
