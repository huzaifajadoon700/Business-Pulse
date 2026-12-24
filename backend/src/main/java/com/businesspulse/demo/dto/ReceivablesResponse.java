package com.businesspulse.demo.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ReceivablesResponse(
        BigDecimal total,
        BigDecimal overdue,
        List<AgeGroup> ageGroups,
        List<OpenInvoice> invoices,
        // Completed orders that still need an invoice
        long ordersWithoutInvoice,
        BigDecimal valueWithoutInvoice
) {

    public record AgeGroup(
            String label,
            int invoiceCount,
            BigDecimal amount
    ) {
    }

    public record OpenInvoice(
            Long invoiceId,
            String invoiceNumber,
            String customerName,
            LocalDate invoiceDate,
            LocalDate dueDate,
            long daysOverdue,
            BigDecimal grandTotal,
            BigDecimal paidAmount,
            BigDecimal balance
    ) {
    }
}
