
package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.ChangePasswordRequest;
import com.businesspulse.demo.dto.UpdateProfileRequest;
import com.businesspulse.demo.entity.User;
import com.businesspulse.demo.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccountService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ActivityLogService activityLogService;

    public AccountService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            ActivityLogService activityLogService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.activityLogService = activityLogService;
    }

    public User getMyProfile(String email) {
        return findUser(email);
    }

    // Update profile
    public User updateProfile(
            String email,
            UpdateProfileRequest request) {

        User user = findUser(email);

        String oldName = user.getFullName();
        String newName = request.getFullName().trim();

        user.setFullName(newName);

        User savedUser = userRepository.save(user);

        // Log only when the name actually changes
        if (!oldName.equals(newName)) {
            activityLogService.logActivity(
                    email,
                    "UPDATE_PROFILE",
                    "USER",
                    savedUser.getId(),
                    "Updated profile name from "
                            + oldName + " to " + newName
            );
        }

        return savedUser;
    }

    // Change password
    public void changePassword(
            String email,
            ChangePasswordRequest request) {

        User user = findUser(email);

        if (!passwordEncoder.matches(
                request.getCurrentPassword(),
                user.getPassword())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Current password is incorrect"
            );
        }

        if (passwordEncoder.matches(
                request.getNewPassword(),
                user.getPassword())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "New password must be different from current password"
            );
        }

        user.setPassword(
                passwordEncoder.encode(request.getNewPassword())
        );

        User savedUser = userRepository.save(user);

        activityLogService.logActivity(
                email,
                "CHANGE_PASSWORD",
                "USER",
                savedUser.getId(),
                "Changed account password"
        );
    }

    private User findUser(String email) {

        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User account not found"
                ));
    }
}
