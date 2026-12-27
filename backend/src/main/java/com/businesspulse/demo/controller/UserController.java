
package com.businesspulse.demo.controller;

import com.businesspulse.demo.dto.RegisterRequest;
import com.businesspulse.demo.dto.UserResponse;
import com.businesspulse.demo.dto.UpdateUserRoleRequest;
import com.businesspulse.demo.entity.User;
import com.businesspulse.demo.service.UserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "User Management", description = "Admin-only APIs for managing registered users.")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @Operation(summary = "Get all users", description = "Retrieves all registered users. Admin access required.")
    @ApiResponse(responseCode = "200", description = "Users retrieved successfully")
    @ApiResponse(responseCode = "403", description = "Admin access required")
    public List<UserResponse> getAllUsers() {

        List<User> users = userService.getAllUsers();

        return users.stream()
                .map(UserResponse::new)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add user", description = "Creates a staff account. Admin access required.")
    public UserResponse createUser(
            @Valid @RequestBody RegisterRequest request,
            Authentication authentication) {

        return new UserResponse(
                userService.createUser(request, authentication.getName()));
    }

    @PutMapping("/{id}/role")
    @Operation(
            summary = "Update user role",
            description = "Changes a registered user's role. Admin access required."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "User role updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid role or operation"),
            @ApiResponse(responseCode = "403", description = "Admin access required"),
            @ApiResponse(responseCode = "404", description = "User not found")
    })
    public UserResponse updateUserRole(
            @Parameter(description = "User ID", example = "2")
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

    @DeleteMapping("/{id}")
    @Operation(
            summary = "Delete user",
            description = "Deletes a registered user. Admin access required."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "User deleted successfully"),
            @ApiResponse(responseCode = "403", description = "Admin access required"),
            @ApiResponse(responseCode = "404", description = "User not found")
    })
    public String deleteUser(
            @Parameter(description = "User ID", example = "2")
            @PathVariable Long id,
            Authentication authentication) {

        userService.deleteUser(id, authentication.getName());

        return "User deleted successfully";
    }
}
