package com.businesspulse.demo.dto;

import java.math.BigDecimal;
import java.util.List;

public record AccountingOverviewResponse(
        BigDecimal netProfitThisMonth,
        BigDecimal netProfitLastMonth,
        BigDecimal cashBalance,
        BigDecimal receivables,
        BigDecimal overdueReceivables,
        BigDecimal payables,
        List<MonthlyResult> months
) {

    public record MonthlyResult(
            String month,
            BigDecimal netSales,
            BigDecimal costs,
            BigDecimal netProfit
    ) {
    }
}
