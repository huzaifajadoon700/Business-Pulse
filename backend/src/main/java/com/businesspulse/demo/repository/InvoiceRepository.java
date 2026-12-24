
package com.businesspulse.demo.repository;

import com.businesspulse.demo.entity.Invoice;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    @Override
    @EntityGraph(attributePaths = {"customer", "items"})
    List<Invoice> findAll();

    @Override
    @EntityGraph(attributePaths = {"customer", "items"})
    Optional<Invoice> findById(Long id);

    @EntityGraph(attributePaths = {"customer", "items"})
    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);

    boolean existsBySalesOrderId(Long salesOrderId);

    @EntityGraph(attributePaths = {"customer", "items"})
    List<Invoice> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"customer", "items"})
    Optional<Invoice> findBySalesOrderId(Long salesOrderId);

    // Return IDs of sales orders that already have invoices
    @Query("SELECT i.salesOrder.id FROM Invoice i WHERE i.salesOrder IS NOT NULL")
    List<Long> findAllInvoicedSalesOrderIds();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Invoice i WHERE i.id = :id")
    @EntityGraph(attributePaths = {"customer", "items"})
    Optional<Invoice> findByIdForUpdate(@Param("id") Long id);

    // Locks the invoice so a payment cannot be recorded while its order is cancelled
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Invoice i WHERE i.salesOrder.id = :salesOrderId")
    Optional<Invoice> findBySalesOrderIdForUpdate(@Param("salesOrderId") Long salesOrderId);

    // Valid invoices only: older cancelled orders can still have an open invoice
    @Query("""
            SELECT i FROM Invoice i
            JOIN FETCH i.customer
            WHERE i.paymentStatus <> 'CANCELLED'
            AND LOWER(i.salesOrder.status) <> 'cancelled'
            AND i.balance > 0
            ORDER BY i.dueDate, i.id
            """)
    List<Invoice> findUnpaid();

    @Query("""
            SELECT i FROM Invoice i
            JOIN FETCH i.customer
            WHERE i.paymentStatus <> 'CANCELLED'
            AND LOWER(i.salesOrder.status) <> 'cancelled'
            AND i.invoiceDate <= :to
            ORDER BY i.invoiceDate
            """)
    List<Invoice> findValidUntil(@Param("to") LocalDate to);

    // Sales order ID and invoice discount
    @Query("""
            SELECT i.salesOrder.id, i.discount FROM Invoice i
            WHERE i.paymentStatus <> 'CANCELLED' AND i.discount > 0
            """)
    List<Object[]> getDiscountsByOrder();

    @Query("""
            SELECT i FROM Invoice i
            JOIN FETCH i.customer
            WHERE i.paidAmount > 0
            AND (i.paymentStatus = 'CANCELLED'
                OR LOWER(i.salesOrder.status) = 'cancelled')
            ORDER BY i.id
            """)
    List<Invoice> findCancelledWithPayments();
}
