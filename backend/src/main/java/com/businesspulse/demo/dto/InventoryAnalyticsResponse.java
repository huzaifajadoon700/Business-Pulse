package com.businesspulse.demo.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record InventoryAnalyticsResponse(
        int days,
        long unitsSold,
        BigDecimal costOfUnitsSold,
        int outOfStockProducts,
        int runningOutProducts,
        int notSellingProducts,
        BigDecimal notSellingValue,
        List<MonthlyFlow> monthlyFlow,
        List<ProductPerformance> products
) {

    public record MonthlyFlow(
            String month,
            long unitsIn,
            long unitsOut
    ) {
    }

    // daysOfStockLeft is null when nothing was sold in the period
    public record ProductPerformance(
            Long productId,
            String name,
            String sku,
            int stockQuantity,
            long unitsSold,
            BigDecimal averageDailySales,
            Long daysOfStockLeft,
            LocalDateTime lastSoldAt,
            BigDecimal stockValue,
            String status
    ) {
    }
}
