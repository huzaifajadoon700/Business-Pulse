package com.businesspulse.demo.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PayablesResponse(
        BigDecimal total,
        BigDecimal suppliers,
        BigDecimal salaries,
        BigDecimal refunds,
        BigDecimal salesTax,
        List<PurchaseBill> purchases,
        List<RefundDue> refundsDue
) {

    // Only goods already received are owed
    public record PurchaseBill(
            Long purchaseId,
            String supplierName,
            LocalDate orderDate,
            String status,
            BigDecimal receivedValue,
            BigDecimal paidAmount,
            BigDecimal balance
    ) {
    }

    public record RefundDue(
            Long invoiceId,
            String invoiceNumber,
            String customerName,
            BigDecimal paidAmount,
            BigDecimal refundedAmount,
            BigDecimal balance
    ) {
    }
}
