
package com.businesspulse.demo.repository;

import com.businesspulse.demo.entity.Expense;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    List<Expense> findAllByOrderByExpenseDateDescIdDesc();

    List<Expense> findByActiveTrueOrderByExpenseDateDescIdDesc();

    List<Expense> findByCategoryIdOrderByExpenseDateDesc(Long categoryId);

    List<Expense> findByActiveTrueAndCategoryIdOrderByExpenseDateDesc(
            Long categoryId
    );
    @Query("""
        SELECT COALESCE(SUM(e.amount), 0)
        FROM Expense e
        WHERE e.active = true
        """)
    BigDecimal getTotalActiveExpenses();

    @Query("""
        SELECT e.category.name, COALESCE(SUM(e.amount), 0)
        FROM Expense e
        WHERE e.active = true
        GROUP BY e.category.name
        ORDER BY SUM(e.amount) DESC
        """)
    List<Object[]> getExpensesByCategory();

    @Query(value = """
        SELECT TO_CHAR(expense_date, 'YYYY-MM') AS month,
               COALESCE(SUM(amount), 0) AS total
        FROM expenses
        WHERE active = true
          AND expense_date >= DATE_TRUNC('month', CURRENT_DATE) - INTERVAL '5 months'
          AND expense_date < DATE_TRUNC('month', CURRENT_DATE) + INTERVAL '1 month'
        GROUP BY TO_CHAR(expense_date, 'YYYY-MM')
        ORDER BY month
        """, nativeQuery = true)
    List<Object[]> getMonthlyExpenseTotals();

    @EntityGraph(attributePaths = "category")
    List<Expense> findByActiveTrueAndExpenseDateBetween(
            LocalDate from, LocalDate to);
}
