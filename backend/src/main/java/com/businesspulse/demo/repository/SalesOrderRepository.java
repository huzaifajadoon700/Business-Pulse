
package com.businesspulse.demo.repository;

import com.businesspulse.demo.entity.SalesOrder;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface SalesOrderRepository extends JpaRepository<SalesOrder, Long> {

    // Fetch orders with customer, items, products and product categories
    @EntityGraph(attributePaths = {
            "customer",
            "items",
            "items.product",
            "items.product.category"
    })
    @Override
    List<SalesOrder> findAll();

    // Fetch a single order with all related data
    @EntityGraph(attributePaths = {
            "customer",
            "items",
            "items.product",
            "items.product.category"
    })
    @Override
    Optional<SalesOrder> findById(Long id);

    // Fetch orders by customer with all related data
    @EntityGraph(attributePaths = {
            "customer",
            "items",
            "items.product",
            "items.product.category"
    })
    List<SalesOrder> findByCustomerId(Long customerId);

    // Find orders by status
    List<SalesOrder> findByStatusIgnoreCase(String status);

    // Count orders by status
    long countByStatusIgnoreCase(String status);

    // Calculate total value of all orders
    @Query("""
            SELECT COALESCE(SUM(o.totalAmount), 0)
            FROM SalesOrder o
            """)
    BigDecimal getTotalOrderValue();

    // Calculate total order value by status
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

    // Get top customers by order value
    @Query("""
            SELECT c.id, c.name, c.email,
                   COUNT(o.id),
                   COALESCE(SUM(o.totalAmount), 0)
            FROM SalesOrder o
            JOIN o.customer c
            GROUP BY c.id, c.name, c.email
            ORDER BY SUM(o.totalAmount) DESC
            """)
    List<Object[]> getTopCustomersByOrderValue();

    // Get monthly order counts
    @Query(value = """
            SELECT TO_CHAR(order_date, 'YYYY-MM') AS month,
                   COUNT(*) AS total
            FROM orders
            GROUP BY TO_CHAR(order_date, 'YYYY-MM')
            ORDER BY month
            """, nativeQuery = true)
    List<Object[]> getMonthlyOrderCounts();
}
