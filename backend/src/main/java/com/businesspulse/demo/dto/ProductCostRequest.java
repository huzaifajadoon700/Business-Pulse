package com.businesspulse.demo.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProductCostRequest(

        @NotNull(message = "Cost price is required")
        @DecimalMin(value = "0.01", message = "Cost price must be greater than zero")
        @Digits(integer = 10, fraction = 2, message = "Cost price is not valid")
        BigDecimal unitCost,

        @NotBlank(message = "Reason is required")
        @Size(max = 300, message = "Reason cannot be longer than 300 characters")
        String reason

) {
}
