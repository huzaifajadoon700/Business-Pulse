
package com.businesspulse.demo.repository;

import com.businesspulse.demo.entity.PurchaseOrder;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface PurchaseOrderRepository
        extends JpaRepository<PurchaseOrder, Long> {

    @Override
    @EntityGraph(attributePaths = {
            "supplier",
            "items",
            "items.product",
            "items.product.category"
    })
    List<PurchaseOrder> findAll();

    @Override
    @EntityGraph(attributePaths = {
            "supplier",
            "items",
            "items.product",
            "items.product.category"
    })
    Optional<PurchaseOrder> findById(Long id);

    long countByStatusIgnoreCase(String status);

    @Query("""
            SELECT COALESCE(SUM(p.totalAmount), 0)
            FROM PurchaseOrder p
            WHERE UPPER(p.status) <> 'CANCELLED'
            """)
    BigDecimal getTotalPurchaseValueExcludingCancelled();

    @EntityGraph(attributePaths = {
            "supplier",
            "items"
    })
    List<PurchaseOrder> findTop5ByOrderByCreatedAtDescIdDesc();
}
