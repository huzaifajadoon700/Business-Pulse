package com.businesspulse.demo.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record StockMovementReportResponse(
        int movementCount,
        long unitsIn,
        long unitsOut,
        long netChange,
        List<TypeTotal> types,
        List<Movement> movements
) {

    public record TypeTotal(
            String type,
            int movementCount,
            long unitsIn,
            long unitsOut
    ) {
    }

    // totalValue is null when the cost was not known at the time
    public record Movement(
            Long id,
            LocalDateTime createdAt,
            Long productId,
            String productName,
            String sku,
            String type,
            int previousQuantity,
            int quantityChange,
            int newQuantity,
            BigDecimal unitCost,
            BigDecimal totalValue,
            String reason
    ) {
    }
}
