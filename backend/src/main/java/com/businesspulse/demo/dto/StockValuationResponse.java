package com.businesspulse.demo.dto;

import java.math.BigDecimal;
import java.util.List;

// Money values are null for products whose cost is not known.
public record StockValuationResponse(
        long totalUnits,
        BigDecimal costValue,
        BigDecimal retailValue,
        BigDecimal potentialProfit,
        int productsWithoutCost,
        List<CategoryValue> categories,
        List<Item> items
) {

    public record CategoryValue(
            String category,
            long units,
            BigDecimal costValue,
            BigDecimal retailValue
    ) {
    }

    public record Item(
            Long productId,
            String name,
            String sku,
            String category,
            boolean active,
            int stockQuantity,
            BigDecimal averageCost,
            BigDecimal price,
            BigDecimal costValue,
            BigDecimal retailValue,
            BigDecimal potentialProfit
    ) {
    }
}
