
package com.businesspulse.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record InventoryAdjustmentRequest(

        @NotNull(message = "Product ID is required")
        Long productId,

        @NotNull(message = "Quantity change is required")
        Integer quantityChange,

        @NotBlank(message = "Adjustment reason is required")
        String reason

) {
}
