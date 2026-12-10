
package com.businesspulse.demo.controller;

import com.businesspulse.demo.dto.UserResponse;
import com.businesspulse.demo.dto.UpdateUserRoleRequest;
import com.businesspulse.demo.entity.User;
import com.businesspulse.demo.service.UserService;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // Get all registered users
    @GetMapping
    public List<UserResponse> getAllUsers() {

        List<User> users = userService.getAllUsers();

        return users.stream()
                .map(UserResponse::new)
                .toList();
    }

    // Update a user's role
    @PutMapping("/{id}/role")
    public UserResponse updateUserRole(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRoleRequest request,
            Authentication authentication) {

        User updatedUser = userService.updateUserRole(
                id,
                request.getRole(),
                authentication.getName()
        );

        return new UserResponse(updatedUser);
    }

    // Delete a user
    @DeleteMapping("/{id}")
    public String deleteUser(
            @PathVariable Long id,
            Authentication authentication) {

        userService.deleteUser(id, authentication.getName());

        return "User deleted successfully";
    }
}
