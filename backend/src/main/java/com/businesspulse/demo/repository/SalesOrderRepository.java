
package com.businesspulse.demo.repository;

import com.businesspulse.demo.entity.SalesOrder;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface SalesOrderRepository extends JpaRepository<SalesOrder, Long> {

    List<SalesOrder> findByCustomerId(Long customerId);

    List<SalesOrder> findByStatusIgnoreCase(String status);

    // Count orders by status
    long countByStatusIgnoreCase(String status);

    // Total value of all orders
    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM SalesOrder o")
    BigDecimal getTotalOrderValue();

    // Revenue from orders with a specific status
    @Query("""
        SELECT COALESCE(SUM(o.totalAmount), 0)
        FROM SalesOrder o
        WHERE LOWER(o.status) = LOWER(:status)
    """)
    BigDecimal getTotalAmountByStatus(@Param("status") String status);

    // Count orders grouped by status
    @Query("""
        SELECT o.status, COUNT(o.id)
        FROM SalesOrder o
        GROUP BY o.status
        ORDER BY o.status
    """)
    List<Object[]> countOrdersByStatus();

    // Top customers ranked by total order value
    @Query("""
        SELECT c.id, c.name, c.email,
               COUNT(o.id), COALESCE(SUM(o.totalAmount), 0)
        FROM SalesOrder o
        JOIN o.customer c
        GROUP BY c.id, c.name, c.email
        ORDER BY SUM(o.totalAmount) DESC
    """)
    List<Object[]> getTopCustomersByOrderValue();

    // Monthly order counts
    @Query(value = """
        SELECT TO_CHAR(order_date, 'YYYY-MM') AS month,
               COUNT(*) AS total
        FROM orders
        GROUP BY TO_CHAR(order_date, 'YYYY-MM')
        ORDER BY month
    """, nativeQuery = true)
    List<Object[]> getMonthlyOrderCounts();
}
