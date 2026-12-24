package com.businesspulse.demo.repository;

import com.businesspulse.demo.entity.InventoryMovement;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface InventoryMovementRepository
        extends JpaRepository<InventoryMovement, Long> {

    List<InventoryMovement> findByProductIdOrderByCreatedAtDesc(Long productId);

    List<InventoryMovement> findAllByOrderByCreatedAtDesc();

    // From is included, to is not
    @EntityGraph(attributePaths = {"product", "product.category"})
    @Query("""
            SELECT m FROM InventoryMovement m
            WHERE m.createdAt >= :from AND m.createdAt < :to
            ORDER BY m.createdAt DESC, m.id DESC
            """)
    List<InventoryMovement> findInPeriod(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    // Product ID and the time of its latest sale
    @Query("""
            SELECT m.product.id, MAX(m.createdAt)
            FROM InventoryMovement m
            WHERE m.movementType = 'SALE'
            GROUP BY m.product.id
            """)
    List<Object[]> getLastSaleTimes();

    long countByProductId(Long productId);

    long countByProductIdAndMovementType(Long productId, String movementType);

    void deleteByProductId(Long productId);

    // Movements saved before movement types existed are recognised by the
    // reason text that the system wrote for them.
    @Modifying
    @Query("""
            UPDATE InventoryMovement m
            SET m.movementType = CASE
                WHEN m.reason LIKE 'Purchase Order #%' THEN 'PURCHASE'
                WHEN m.reason LIKE 'Stock deducted for completed order #%' THEN 'SALE'
                WHEN m.reason LIKE 'Stock restored after cancellation of order #%' THEN 'SALE_RETURN'
                ELSE 'ADJUSTMENT'
            END
            WHERE m.movementType IS NULL
            """)
    int fillMissingMovementTypes();
}
