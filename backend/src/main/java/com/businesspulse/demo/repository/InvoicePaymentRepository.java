
package com.businesspulse.demo.repository;

import com.businesspulse.demo.entity.InvoicePayment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InvoicePaymentRepository
        extends JpaRepository<InvoicePayment, Long> {

    List<InvoicePayment> findByInvoiceIdOrderByPaymentDateDescIdDesc(
            Long invoiceId
    );
}
