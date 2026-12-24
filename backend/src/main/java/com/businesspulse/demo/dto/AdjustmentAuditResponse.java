package com.businesspulse.demo.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record AdjustmentAuditResponse(
        int adjustmentCount,
        long unitsAdded,
        long unitsRemoved,
        BigDecimal valueRemoved,
        int removalsWithoutCost,
        List<CategoryTotal> categories,
        List<Adjustment> adjustments
) {

    public record CategoryTotal(
            String category,
            int adjustmentCount,
            long unitsAdded,
            long unitsRemoved,
            BigDecimal valueRemoved
    ) {
    }

    // performedBy is null for adjustments made before it was recorded
    public record Adjustment(
            Long id,
            LocalDateTime createdAt,
            String productName,
            String sku,
            String category,
            int previousQuantity,
            int quantityChange,
            int newQuantity,
            BigDecimal unitCost,
            BigDecimal totalValue,
            String reason,
            String performedBy
    ) {
    }
}
