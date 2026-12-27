
package com.businesspulse.demo.repository;

import com.businesspulse.demo.entity.SalesOrder;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface SalesOrderRepository extends JpaRepository<SalesOrder, Long> {

    @EntityGraph(attributePaths = {
            "customer",
            "items",
            "items.product",
            "items.product.category"
    })
    @Override
    List<SalesOrder> findAll();

    @EntityGraph(attributePaths = {
            "customer",
            "items",
            "items.product",
            "items.product.category"
    })
    @Override
    Optional<SalesOrder> findById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM SalesOrder o WHERE o.id = :id")
    Optional<SalesOrder> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {
            "customer",
            "items",
            "items.product",
            "items.product.category"
    })
    List<SalesOrder> findByCustomerId(Long customerId);

    @EntityGraph(attributePaths = {
            "customer",
            "items",
            "items.product",
            "items.product.category"
    })
    List<SalesOrder> findTop5ByOrderByOrderDateDescIdDesc();

    List<SalesOrder> findByStatusIgnoreCase(String status);

    long countByStatusIgnoreCase(String status);

    @Query("""
            SELECT COALESCE(SUM(o.totalAmount), 0)
            FROM SalesOrder o
            WHERE UPPER(o.status) <> 'CANCELLED'
            """)
    BigDecimal getTotalOrderValue();

    @Query("""
            SELECT COALESCE(SUM(o.totalAmount), 0)
            FROM SalesOrder o
            WHERE LOWER(o.status) = LOWER(:status)
            """)
    BigDecimal getTotalAmountByStatus(@Param("status") String status);

    @Query("""
            SELECT o.status, COUNT(o.id)
            FROM SalesOrder o
            GROUP BY o.status
            ORDER BY o.status
            """)
    List<Object[]> countOrdersByStatus();

    @Query("""
            SELECT c.id, c.name, c.email,
                   COUNT(o.id),
                   COALESCE(SUM(o.totalAmount), 0)
            FROM SalesOrder o
            JOIN o.customer c
            WHERE LOWER(o.status) <> 'cancelled'
            GROUP BY c.id, c.name, c.email
            ORDER BY SUM(o.totalAmount) DESC
            """)
    List<Object[]> getTopCustomersByOrderValue();

    @Query(value = """
            SELECT TO_CHAR(order_date, 'YYYY-MM') AS month,
                   COUNT(*) AS total
            FROM orders
            WHERE LOWER(status) <> 'cancelled'
            GROUP BY TO_CHAR(order_date, 'YYYY-MM')
            ORDER BY month
            """, nativeQuery = true)
    List<Object[]> getMonthlyOrderCounts();
    @Query(value = """
        SELECT TO_CHAR(order_date, 'YYYY-MM') AS month,
               COALESCE(SUM(total_amount), 0) AS total
        FROM orders
        WHERE LOWER(status) = 'completed'
          AND order_date >= DATE_TRUNC('month', CURRENT_DATE) - INTERVAL '5 months'
          AND order_date < DATE_TRUNC('month', CURRENT_DATE) + INTERVAL '1 month'
        GROUP BY TO_CHAR(order_date, 'YYYY-MM')
        ORDER BY month
        """, nativeQuery = true)
    List<Object[]> getMonthlySalesRevenue();
    @Query("""
        SELECT p.id,
               p.name,
               p.sku,
               SUM(i.quantity),
               SUM(i.lineTotal)
        FROM OrderItem i
        JOIN i.order o
        JOIN i.product p
        WHERE LOWER(o.status) = 'completed'
        GROUP BY p.id, p.name, p.sku
        ORDER BY SUM(i.quantity) DESC
        """)
    List<Object[]> getBestSellingProducts();

    @EntityGraph(attributePaths = {
            "customer",
            "items",
            "items.product",
            "items.product.category"
    })
    @Query("""
            SELECT o FROM SalesOrder o
            WHERE LOWER(o.status) = 'completed'
            AND o.orderDate BETWEEN :from AND :to
            """)
    List<SalesOrder> findCompletedBetween(
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    // One row: number of completed orders without an invoice, and their value
    @Query("""
            SELECT COUNT(o.id), COALESCE(SUM(o.totalAmount), 0)
            FROM SalesOrder o
            WHERE LOWER(o.status) = 'completed'
            AND NOT EXISTS (
                SELECT i.id FROM Invoice i WHERE i.salesOrder = o
            )
            """)
    List<Object[]> getCompletedWithoutInvoice();

    boolean existsByCustomerId(Long customerId);

    @Query("SELECT COUNT(i) > 0 FROM OrderItem i WHERE i.product.id = :productId")
    boolean existsByProductId(@Param("productId") Long productId);
}
