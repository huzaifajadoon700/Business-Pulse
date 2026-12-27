
package com.businesspulse.demo.repository;

import com.businesspulse.demo.entity.PurchaseOrder;
import com.businesspulse.demo.entity.PurchaseOrderItem;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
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

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PurchaseOrder p WHERE p.id = :id")
    Optional<PurchaseOrder> findByIdForUpdate(@Param("id") Long id);

    // Product ID and units ordered but not received yet
    @Query("""
            SELECT i.product.id, SUM(i.quantityOrdered - i.quantityReceived)
            FROM PurchaseOrderItem i
            WHERE i.purchaseOrder.status IN ('ORDERED', 'PARTIALLY_RECEIVED')
            GROUP BY i.product.id
            """)
    List<Object[]> getUnitsOnOrder();

    // Newest purchases first, so the first item per product is the latest
    @Query("""
            SELECT i FROM PurchaseOrderItem i
            JOIN FETCH i.purchaseOrder o
            JOIN FETCH o.supplier
            WHERE o.status <> 'CANCELLED'
            AND i.product.id IN :productIds
            ORDER BY o.createdAt DESC, i.id DESC
            """)
    List<PurchaseOrderItem> findPurchaseHistory(
            @Param("productIds") Collection<Long> productIds);

    // Product ID, total cost and units received, for products with no cost yet
    @Query("""
            SELECT i.product.id, SUM(i.quantityReceived * i.unitCost),
                   SUM(i.quantityReceived)
            FROM PurchaseOrderItem i
            WHERE i.quantityReceived > 0
            AND i.product.averageCost IS NULL
            GROUP BY i.product.id
            """)
    List<Object[]> getReceivedCostForProductsWithoutCost();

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

    @Query(value = """
        SELECT TO_CHAR(created_at, 'YYYY-MM') AS month,
               COALESCE(SUM(total_amount), 0) AS total
        FROM purchase_orders
        WHERE UPPER(status) <> 'CANCELLED'
          AND created_at >= DATE_TRUNC('month', CURRENT_DATE) - INTERVAL '5 months'
          AND created_at < DATE_TRUNC('month', CURRENT_DATE) + INTERVAL '1 month'
        GROUP BY TO_CHAR(created_at, 'YYYY-MM')
        ORDER BY month
        """, nativeQuery = true)
    List<Object[]> getMonthlyPurchaseExpenses();

    @Query("SELECT COUNT(i) > 0 FROM PurchaseOrderItem i WHERE i.product.id = :productId")
    boolean existsByProductId(@Param("productId") Long productId);
}
