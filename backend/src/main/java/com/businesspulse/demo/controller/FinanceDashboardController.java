
package com.businesspulse.demo.controller;

import com.businesspulse.demo.repository.ExpenseRepository;
import com.businesspulse.demo.repository.PayrollRepository;
import com.businesspulse.demo.repository.SalesOrderRepository;
import com.businesspulse.demo.service.AccountingReportService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/dashboard")
public class FinanceDashboardController {

    private final ExpenseRepository expenseRepository;
    private final SalesOrderRepository salesOrderRepository;
    private final PayrollRepository payrollRepository;
    private final AccountingReportService accountingReportService;

    public FinanceDashboardController(
            ExpenseRepository expenseRepository,
            SalesOrderRepository salesOrderRepository,
            PayrollRepository payrollRepository,
            AccountingReportService accountingReportService
    ) {
        this.expenseRepository = expenseRepository;
        this.salesOrderRepository = salesOrderRepository;
        this.payrollRepository = payrollRepository;
        this.accountingReportService = accountingReportService;
    }

    @GetMapping("/finance-summary")
    public ResponseEntity<Map<String, Object>> getFinanceSummary(
            Authentication authentication) {

        BigDecimal totalRevenue =
                salesOrderRepository.getTotalAmountByStatus("COMPLETED");

        BigDecimal totalExpenses =
                expenseRepository.getTotalActiveExpenses();

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("totalRevenue", totalRevenue);
        result.put("totalExpenses", totalExpenses);

        // Net profit would reveal total salaries, so both are admin-only
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        "ROLE_ADMIN".equals(authority.getAuthority()));

        if (isAdmin) {
            BigDecimal totalPayroll = payrollRepository.getTotalPaid();

            result.put("totalPayroll", totalPayroll);
            // Same figure as the accounting page: includes product costs
            result.put("netProfit", accountingReportService
                    .getProfitAndLoss(null, null)
                    .netProfit());
        }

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
