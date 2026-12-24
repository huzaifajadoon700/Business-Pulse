package com.businesspulse.demo.dto;

import java.math.BigDecimal;
import java.util.List;

public record TaxSummaryResponse(
        BigDecimal taxableSales,
        BigDecimal taxCharged,
        BigDecimal taxPaid,
        // Everything charged minus everything paid, up to today
        BigDecimal taxOwed,
        List<MonthlyTax> months
) {

    public record MonthlyTax(
            String month,
            int invoiceCount,
            BigDecimal taxableSales,
            BigDecimal taxCharged
    ) {
    }
}
