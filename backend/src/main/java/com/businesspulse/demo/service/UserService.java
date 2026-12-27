
package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.RegisterRequest;
import com.businesspulse.demo.entity.User;
import com.businesspulse.demo.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ActivityLogService activityLogService;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            ActivityLogService activityLogService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.activityLogService = activityLogService;
    }

    // An administrator adds an account; it starts with the USER role
    public User createUser(RegisterRequest request, String adminEmail) {

        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email is already registered"
            );
        }

        User user = new User();
        user.setFullName(request.getFullName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole("USER");

        User savedUser = userRepository.save(user);

        activityLogService.logActivity(
                adminEmail,
                "CREATE",
                "USER",
                savedUser.getId(),
                "Created user: " + savedUser.getEmail()
        );

        return savedUser;
    }

    // Find user by email
    public User getUserByEmail(String email) {

        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found")
                );
    }

    // Get all users
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    // Update user role
    public User updateUserRole(Long id, String newRole, String adminEmail) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));

        if (user.getEmail().equalsIgnoreCase(adminEmail)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "You cannot change your own role"
            );
        }

        String role = newRole.toUpperCase();

        if (!role.equals("ADMIN") && !role.equals("USER")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid role"
            );
        }

        if (user.getRole().equalsIgnoreCase("ADMIN")
                && role.equals("USER")
                && userRepository.countByRoleIgnoreCase("ADMIN") <= 1) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot demote the last administrator"
            );
        }

        String previousRole = user.getRole();

        user.setRole(role);

        User savedUser = userRepository.save(user);

        // Record role change only when the role actually changes
        if (!previousRole.equalsIgnoreCase(role)) {
            activityLogService.logActivity(
                    adminEmail,
                    "UPDATE_ROLE",
                    "USER",
                    savedUser.getId(),
                    "Changed role of " + savedUser.getEmail()
                            + " from " + previousRole
                            + " to " + role
            );
        }

        return savedUser;
    }

    // Delete user
    public void deleteUser(Long id, String adminEmail) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));

        if (user.getEmail().equalsIgnoreCase(adminEmail)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "You cannot delete your own account"
            );
        }

        if (user.getRole().equalsIgnoreCase("ADMIN")
                && userRepository.countByRoleIgnoreCase("ADMIN") <= 1) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot delete the last administrator"
            );
        }

        // Record deletion before removing the user
        activityLogService.logActivity(
                adminEmail,
                "DELETE",
                "USER",
                user.getId(),
                "Deleted user: " + user.getEmail()
        );

        userRepository.delete(user);
    }
}
