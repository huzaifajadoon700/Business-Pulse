package com.businesspulse.demo.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PayrollPaymentRequest(
        @NotNull(message = "Payment amount is required")
        @DecimalMin(value = "0.01", message = "Payment amount must be greater than zero")
        @Digits(integer = 10, fraction = 2, message = "Payment amount can have at most 2 decimal places")
        BigDecimal amount,

        LocalDate paymentDate,

        @NotBlank(message = "Payment method is required")
        @Size(max = 50, message = "Payment method cannot exceed 50 characters")
        String paymentMethod,

        @Size(max = 100, message = "Reference number cannot exceed 100 characters")
        String referenceNumber
) {}
