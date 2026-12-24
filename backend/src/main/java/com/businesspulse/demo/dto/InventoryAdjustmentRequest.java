package com.businesspulse.demo.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record InventoryAdjustmentRequest(

        @NotNull(message = "Product ID is required")
        Long productId,

        @NotNull(message = "Quantity change is required")
        @Min(value = -1000000, message = "Quantity change is too large")
        @Max(value = 1000000, message = "Quantity change is too large")
        Integer quantityChange,

        @NotBlank(message = "Adjustment reason is required")
        @Size(max = 500, message = "Reason cannot be longer than 500 characters")
        String reason,

        // Optional, saved as OTHER when left out
        String category,

        // Optional, only for added stock. Current average is used if empty.
        @DecimalMin(value = "0.00", message = "Unit cost cannot be negative")
        @Digits(integer = 10, fraction = 2, message = "Unit cost is not valid")
        BigDecimal unitCost

) {
}
