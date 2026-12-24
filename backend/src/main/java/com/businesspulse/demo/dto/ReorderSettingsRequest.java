package com.businesspulse.demo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ReorderSettingsRequest(

        @NotNull(message = "Reorder level is required")
        @Min(value = 0, message = "Reorder level cannot be negative")
        @Max(value = 1000000, message = "Reorder level is too large")
        Integer lowStockThreshold,

        // Leave empty to let the system suggest a quantity
        @Min(value = 1, message = "Reorder quantity must be at least 1")
        @Max(value = 1000000, message = "Reorder quantity is too large")
        Integer reorderQuantity

) {
}
