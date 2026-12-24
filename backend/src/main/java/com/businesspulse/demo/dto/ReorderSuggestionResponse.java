package com.businesspulse.demo.dto;

import java.math.BigDecimal;

public record ReorderSuggestionResponse(
        Long productId,
        String name,
        String sku,
        String category,
        int stockQuantity,
        int lowStockThreshold,
        Integer reorderQuantity,
        long unitsOnOrder,
        long suggestedQuantity,
        Long supplierId,
        String supplierName,
        BigDecimal lastUnitCost,
        BigDecimal estimatedCost
) {
}
