package com.businesspulse.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class UpdateUserRoleRequest {

    @NotBlank(message = "Role is required")
    @Pattern(
            regexp = "ADMIN|USER",
            flags = Pattern.Flag.CASE_INSENSITIVE,
            message = "Role must be ADMIN or USER"
    )
    private String role;

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
}