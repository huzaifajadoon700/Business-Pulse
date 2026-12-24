package com.businesspulse.demo.dto;

import java.math.BigDecimal;
import java.util.List;

public record ProfitAndLossResponse(
        BigDecimal sales,
        BigDecimal discounts,
        BigDecimal netSales,
        BigDecimal costOfGoodsSold,
        BigDecimal grossProfit,
        // Percent of net sales, or null when there were no sales
        BigDecimal grossMargin,
        BigDecimal otherIncome,
        List<ExpenseLine> expenses,
        BigDecimal totalExpenses,
        BigDecimal salaries,
        BigDecimal stockLosses,
        BigDecimal netProfit,
        // Older sales have no saved cost, so today's average cost is used
        int salesWithEstimatedCost,
        // No cost is known at all, so profit is higher than it should be
        int salesWithoutCost
) {

    public record ExpenseLine(
            String category,
            BigDecimal amount
    ) {
    }
}
