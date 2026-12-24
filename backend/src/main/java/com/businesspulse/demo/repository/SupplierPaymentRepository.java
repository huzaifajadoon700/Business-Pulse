package com.businesspulse.demo.repository;

import com.businesspulse.demo.entity.SupplierPayment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface SupplierPaymentRepository
        extends JpaRepository<SupplierPayment, Long> {

    @Query("""
            SELECT p FROM SupplierPayment p
            JOIN FETCH p.purchaseOrder o
            JOIN FETCH o.supplier
            WHERE p.paymentDate <= :to
            """)
    List<SupplierPayment> findUntil(@Param("to") LocalDate to);

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0) FROM SupplierPayment p
            WHERE p.purchaseOrder.id = :purchaseId
            """)
    BigDecimal getTotalPaid(@Param("purchaseId") Long purchaseId);

    // Purchase order ID and amount paid
    @Query("""
            SELECT p.purchaseOrder.id, SUM(p.amount) FROM SupplierPayment p
            GROUP BY p.purchaseOrder.id
            """)
    List<Object[]> getTotalsByPurchase();
}
