
package com.businesspulse.demo.controller;

import com.businesspulse.demo.dto.ChangePasswordRequest;
import com.businesspulse.demo.dto.UpdateProfileRequest;
import com.businesspulse.demo.dto.UserResponse;
import com.businesspulse.demo.entity.User;
import com.businesspulse.demo.service.AccountService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import jakarta.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/account")
@Tag(name = "Account Settings", description = "APIs for managing the authenticated user's account.")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/me")
    @Operation(
            summary = "Get my profile",
            description = "Retrieves the profile of the currently authenticated user."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Profile retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Authentication required")
    })
    public UserResponse getMyProfile(Authentication authentication) {

        User user = accountService.getMyProfile(
                authentication.getName()
        );

        return new UserResponse(user);
    }

    @PutMapping("/me/profile")
    @Operation(
            summary = "Update my profile",
            description = "Updates the full name or other supported profile information of the authenticated user."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Profile updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid profile data"),
            @ApiResponse(responseCode = "401", description = "Authentication required")
    })
    public UserResponse updateProfile(
            @Valid @RequestBody UpdateProfileRequest request,
            Authentication authentication) {

        User updatedUser = accountService.updateProfile(
                authentication.getName(),
                request
        );

        return new UserResponse(updatedUser);
    }

    @PutMapping("/me/password")
    @Operation(
            summary = "Change my password",
            description = "Changes the password of the currently authenticated user."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Password changed successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid password request or current password"),
            @ApiResponse(responseCode = "401", description = "Authentication required")
    })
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
