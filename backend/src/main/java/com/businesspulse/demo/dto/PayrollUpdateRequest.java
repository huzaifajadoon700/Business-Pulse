package com.businesspulse.demo.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record PayrollUpdateRequest(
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
