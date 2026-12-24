package com.businesspulse.demo.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CashFlowResponse(
        BigDecimal openingBalance,
        BigDecimal moneyIn,
        BigDecimal moneyOut,
        BigDecimal netChange,
        BigDecimal closingBalance,
        List<SourceTotal> sources,
        List<Entry> entries
) {

    public record SourceTotal(
            String source,
            BigDecimal moneyIn,
            BigDecimal moneyOut
    ) {
    }

    // amount is negative when money went out
    public record Entry(
            String source,
            Long id,
            LocalDate date,
            String description,
            String paymentMethod,
            String referenceNumber,
            BigDecimal amount
    ) {
    }
}
