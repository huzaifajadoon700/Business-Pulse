
package com.businesspulse.demo.controller;

import com.businesspulse.demo.repository.ExpenseRepository;
import com.businesspulse.demo.repository.SalesOrderRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/dashboard")
public class FinanceDashboardController {

    private final ExpenseRepository expenseRepository;
    private final SalesOrderRepository salesOrderRepository;

    public FinanceDashboardController(
            ExpenseRepository expenseRepository,
            SalesOrderRepository salesOrderRepository
    ) {
        this.expenseRepository = expenseRepository;
        this.salesOrderRepository = salesOrderRepository;
    }

    @GetMapping("/finance-summary")
    public ResponseEntity<Map<String, Object>> getFinanceSummary() {

        BigDecimal totalRevenue =
                salesOrderRepository.getTotalAmountByStatus("COMPLETED");

        BigDecimal totalExpenses =
                expenseRepository.getTotalActiveExpenses();

        BigDecimal netProfit =
                totalRevenue.subtract(totalExpenses);

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("totalRevenue", totalRevenue);
        result.put("totalExpenses", totalExpenses);
        result.put("netProfit", netProfit);

        return ResponseEntity.ok(result);
    }

    @GetMapping("/expenses-by-category")
    public ResponseEntity<List<Map<String, Object>>> getExpensesByCategory() {

        List<Object[]> rows =
                expenseRepository.getExpensesByCategory();

        List<Map<String, Object>> result = new ArrayList<>();

        for (Object[] row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();

            item.put("category", row[0]);
            item.put("total", row[1]);

            result.add(item);
        }

        return ResponseEntity.ok(result);
    }

    @GetMapping("/monthly-expenses")
    public ResponseEntity<List<Map<String, Object>>> getMonthlyExpenses() {

        List<Object[]> rows =
                expenseRepository.getMonthlyExpenseTotals();

        List<Map<String, Object>> result = new ArrayList<>();

        for (Object[] row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();

            item.put("month", row[0]);
            item.put("total", row[1]);

            result.add(item);
        }

        return ResponseEntity.ok(result);
    }
}
