
package com.businesspulse.demo.controller;

import com.businesspulse.demo.dto.UserResponse;
import com.businesspulse.demo.entity.User;
import com.businesspulse.demo.service.UserService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // Only administrators can view all users.
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserResponse> getAllUsers() {

        List<User> users = userService.getAllUsers();

        return users.stream()
                .map(UserResponse::new)
                .toList();
    }
}
