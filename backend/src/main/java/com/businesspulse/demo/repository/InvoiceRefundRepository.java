package com.businesspulse.demo.repository;

import com.businesspulse.demo.entity.InvoiceRefund;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface InvoiceRefundRepository
        extends JpaRepository<InvoiceRefund, Long> {

    @Query("""
            SELECT r FROM InvoiceRefund r
            JOIN FETCH r.invoice i
            JOIN FETCH i.customer
            WHERE r.paymentDate <= :to
            """)
    List<InvoiceRefund> findUntil(@Param("to") LocalDate to);

    @Query("""
            SELECT COALESCE(SUM(r.amount), 0) FROM InvoiceRefund r
            WHERE r.invoice.id = :invoiceId
            """)
    BigDecimal getTotalRefunded(@Param("invoiceId") Long invoiceId);

    // Invoice ID and amount refunded
    @Query("""
            SELECT r.invoice.id, SUM(r.amount) FROM InvoiceRefund r
            GROUP BY r.invoice.id
            """)
    List<Object[]> getTotalsByInvoice();
}
