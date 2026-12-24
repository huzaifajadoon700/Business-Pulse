package com.businesspulse.demo.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record PayrollRequest(
        @NotNull(message = "Employee is required")
        Long employeeId,

        @NotNull(message = "Month is required")
        @Min(value = 1, message = "Month must be between 1 and 12")
        @Max(value = 12, message = "Month must be between 1 and 12")
        Integer month,

        @NotNull(message = "Year is required")
        @Min(value = 2000, message = "Year must be between 2000 and 2100")
        @Max(value = 2100, message = "Year must be between 2000 and 2100")
        Integer year,

        @DecimalMin(value = "0.00", message = "Allowances cannot be negative")
        @Digits(integer = 10, fraction = 2, message = "Allowances can have at most 2 decimal places")
        BigDecimal allowances,

        @DecimalMin(value = "0.00", message = "Bonuses cannot be negative")
        @Digits(integer = 10, fraction = 2, message = "Bonuses can have at most 2 decimal places")
        BigDecimal bonuses,

        @DecimalMin(value = "0.00", message = "Deductions cannot be negative")
        @Digits(integer = 10, fraction = 2, message = "Deductions can have at most 2 decimal places")
        BigDecimal deductions,

        @Size(max = 500, message = "Notes cannot exceed 500 characters")
        String notes
) {}
