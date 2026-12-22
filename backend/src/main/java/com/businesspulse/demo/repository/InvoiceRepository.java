
package com.businesspulse.demo.repository;

import com.businesspulse.demo.entity.Invoice;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    @Override
    @EntityGraph(attributePaths = {
            "customer",
            "items",
            "payments"
    })
    List<Invoice> findAll();

    @Override
    @EntityGraph(attributePaths = {
            "customer",
            "items",
            "payments"
    })
    Optional<Invoice> findById(Long id);

    @EntityGraph(attributePaths = {
            "customer",
            "items",
            "payments"
    })
    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);

    boolean existsBySalesOrderId(Long salesOrderId);

    @EntityGraph(attributePaths = {
            "customer",
            "items",
            "payments"
    })
    List<Invoice> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {
            "customer",
            "items",
            "payments"
    })
    Optional<Invoice> findBySalesOrderId(Long salesOrderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Invoice i WHERE i.id = :id")
    @EntityGraph(attributePaths = {
            "customer",
            "items",
            "payments"
    })
    Optional<Invoice> findByIdForUpdate(@Param("id") Long id);
}
