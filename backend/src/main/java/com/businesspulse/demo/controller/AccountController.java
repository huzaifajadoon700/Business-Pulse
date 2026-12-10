
package com.businesspulse.demo.controller;

import com.businesspulse.demo.dto.ChangePasswordRequest;
import com.businesspulse.demo.dto.UpdateProfileRequest;
import com.businesspulse.demo.dto.UserResponse;
import com.businesspulse.demo.entity.User;
import com.businesspulse.demo.service.AccountService;

import jakarta.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/account")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    // Get logged-in user's profile
    @GetMapping("/me")
    public UserResponse getMyProfile(Authentication authentication) {

        User user = accountService.getMyProfile(
                authentication.getName()
        );

        return new UserResponse(user);
    }

    // Update logged-in user's profile
    @PutMapping("/me/profile")
    public UserResponse updateProfile(
            @Valid @RequestBody UpdateProfileRequest request,
            Authentication authentication) {

        User updatedUser = accountService.updateProfile(
                authentication.getName(),
                request
        );

        return new UserResponse(updatedUser);
    }

    // Change logged-in user's password
    @PutMapping("/me/password")
    public String changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            Authentication authentication) {

        accountService.changePassword(
                authentication.getName(),
                request
        );

        return "Password changed successfully";
    }
}
