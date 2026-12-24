
package com.businesspulse.demo.repository;

import com.businesspulse.demo.entity.InvoicePayment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface InvoicePaymentRepository
        extends JpaRepository<InvoicePayment, Long> {

    List<InvoicePayment> findByInvoiceIdOrderByPaymentDateDescIdDesc(
            Long invoiceId
    );

    @Query("""
            SELECT p FROM InvoicePayment p
            JOIN FETCH p.invoice i
            JOIN FETCH i.customer
            WHERE p.paymentDate <= :to
            """)
    List<InvoicePayment> findUntil(@Param("to") LocalDate to);
}
