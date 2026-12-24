package com.businesspulse.demo.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

// Used for supplier payments and customer refunds
public record AccountPaymentRequest(

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
        @Digits(integer = 10, fraction = 2, message = "Amount can have at most 2 decimal places")
        BigDecimal amount,

        // Today when left out
        @PastOrPresent(message = "Date cannot be in the future")
        LocalDate paymentDate,

        @NotBlank(message = "Payment method is required")
        @Size(max = 50, message = "Payment method cannot exceed 50 characters")
        String paymentMethod,

        @Size(max = 100, message = "Reference number cannot exceed 100 characters")
        String referenceNumber

) {
}
