
package com.businesspulse.demo.service;

import com.businesspulse.demo.entity.Expense;
import com.businesspulse.demo.entity.PurchaseOrder;
import com.businesspulse.demo.entity.SalesOrder;
import com.businesspulse.demo.repository.ExpenseRepository;
import com.businesspulse.demo.repository.PurchaseOrderRepository;
import com.businesspulse.demo.repository.SalesOrderRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class ReportsService {

    private final SalesOrderRepository salesOrderRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final ExpenseRepository expenseRepository;

    public ReportsService(
            SalesOrderRepository salesOrderRepository,
            PurchaseOrderRepository purchaseOrderRepository,
            ExpenseRepository expenseRepository) {

        this.salesOrderRepository = salesOrderRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.expenseRepository = expenseRepository;
    }

    private boolean isWithinRange(
            LocalDate date,
            LocalDate from,
            LocalDate to) {

        if (date == null) return false;

        return (from == null || !date.isBefore(from))
                && (to == null || !date.isAfter(to));
    }

    private BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    // Existing summary API
    public Map<String, Object> getSummary() {

        long totalOrders = salesOrderRepository.count();

        BigDecimal totalOrderValue =
                zeroIfNull(salesOrderRepository.getTotalOrderValue());

        BigDecimal totalRevenue =
                zeroIfNull(
                        salesOrderRepository.getTotalAmountByStatus("Completed")
                );

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("totalOrders", totalOrders);
        response.put("totalOrderValue", totalOrderValue);
        response.put("totalRevenue", totalRevenue);

        return response;
    }

    // Existing orders-by-status API
    public List<Map<String, Object>> getOrdersByStatus() {

        Map<String, Long> statusCounts = new LinkedHashMap<>();

        statusCounts.put("Pending", 0L);
        statusCounts.put("Processing", 0L);
        statusCounts.put("Completed", 0L);
        statusCounts.put("Cancelled", 0L);

        List<Object[]> results =
                salesOrderRepository.countOrdersByStatus();

        for (Object[] row : results) {
            String status = String.valueOf(row[0]);
            Long count = ((Number) row[1]).longValue();
            statusCounts.put(status, count);
        }

        return statusCounts.entrySet()
                .stream()
                .map(entry -> Map.<String, Object>of(
                        "status", entry.getKey(),
                        "count", entry.getValue()
                ))
                .toList();
    }

    // Existing top-customers API
    public List<Map<String, Object>> getTopCustomers() {

        return salesOrderRepository.getTopCustomersByOrderValue()
                .stream()
                .map(row -> Map.<String, Object>of(
                        "customerId", row[0],
                        "customerName", row[1],
                        "email", row[2],
                        "totalOrders", row[3],
                        "totalAmount", row[4]
                ))
                .toList();
    }

    // Existing monthly-orders API
    public List<Map<String, Object>> getMonthlyOrderTrends() {

        return salesOrderRepository.getMonthlyOrderCounts()
                .stream()
                .map(row -> Map.<String, Object>of(
                        "month", row[0],
                        "total", row[1]
                ))
                .toList();
    }

    // Sales report with date filtering
    public Map<String, Object> getSalesReport(
            LocalDate from,
            LocalDate to) {

        List<SalesOrder> orders = salesOrderRepository.findAll()
                .stream()
                .filter(order ->
                        isWithinRange(order.getOrderDate(), from, to))
                .toList();

        BigDecimal totalOrderValue = BigDecimal.ZERO;
        BigDecimal totalRevenue = BigDecimal.ZERO;

        Map<String, Long> statusCounts = new LinkedHashMap<>();
        List<Map<String, Object>> records = new ArrayList<>();

        for (SalesOrder order : orders) {

            BigDecimal amount = zeroIfNull(order.getTotalAmount());
            String status = order.getStatus();

            totalOrderValue = totalOrderValue.add(amount);

            if ("Completed".equalsIgnoreCase(status)) {
                totalRevenue = totalRevenue.add(amount);
            }

            statusCounts.merge(status, 1L, Long::sum);

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", order.getId());
            item.put("orderDate", order.getOrderDate());
            item.put("customerName",
                    order.getCustomer() != null
                            ? order.getCustomer().getName()
                            : "Unknown");
            item.put("status", status);
            item.put("totalAmount", amount);

            records.add(item);
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("totalOrders", orders.size());
        response.put("totalOrderValue", totalOrderValue);
        response.put("totalRevenue", totalRevenue);
        response.put("ordersByStatus", statusCounts);
        response.put("records", records);

        return response;
    }

    // Purchase report with date filtering
    public Map<String, Object> getPurchaseReport(
            LocalDate from,
            LocalDate to) {

        List<PurchaseOrder> purchases = purchaseOrderRepository.findAll()
                .stream()
                .filter(purchase -> purchase.getCreatedAt() != null)
                .filter(purchase -> isWithinRange(
                        purchase.getCreatedAt().toLocalDate(),
                        from,
                        to
                ))
                .toList();

        BigDecimal totalPurchaseValue = BigDecimal.ZERO;
        Map<String, Long> statusCounts = new LinkedHashMap<>();
        List<Map<String, Object>> records = new ArrayList<>();

        for (PurchaseOrder purchase : purchases) {

            String status = purchase.getStatus();
            BigDecimal amount = zeroIfNull(purchase.getTotalAmount());

            if (!"CANCELLED".equalsIgnoreCase(status)) {
                totalPurchaseValue = totalPurchaseValue.add(amount);
            }

            statusCounts.merge(status, 1L, Long::sum);

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", purchase.getId());
            item.put("date", purchase.getCreatedAt().toLocalDate());
            item.put("supplierName",
                    purchase.getSupplier() != null
                            ? purchase.getSupplier().getName()
                            : "Unknown");
            item.put("status", status);
            item.put("totalAmount", amount);

            records.add(item);
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("totalPurchaseOrders", purchases.size());
        response.put("totalPurchaseValue", totalPurchaseValue);
        response.put("ordersByStatus", statusCounts);
        response.put("records", records);

        return response;
    }

    // Expense report with date filtering
    public Map<String, Object> getExpenseReport(
            LocalDate from,
            LocalDate to) {

        List<Expense> expenses = expenseRepository.findAll()
                .stream()
                .filter(expense -> Boolean.TRUE.equals(expense.getActive()))
                .filter(expense ->
                        isWithinRange(expense.getExpenseDate(), from, to))
                .toList();

        BigDecimal totalExpenses = BigDecimal.ZERO;
        Map<String, BigDecimal> categoryTotals = new LinkedHashMap<>();
        List<Map<String, Object>> records = new ArrayList<>();

        for (Expense expense : expenses) {

            BigDecimal amount = zeroIfNull(expense.getAmount());
            totalExpenses = totalExpenses.add(amount);

            String category = expense.getCategory() != null
                    ? expense.getCategory().getName()
                    : "Uncategorized";

            categoryTotals.merge(category, amount, BigDecimal::add);

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", expense.getId());
            item.put("expenseDate", expense.getExpenseDate());
            item.put("category", category);
            item.put("amount", amount);
            item.put("paymentMethod", expense.getPaymentMethod());
            item.put("description", expense.getDescription());

            records.add(item);
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("totalExpenses", totalExpenses);
        response.put("totalExpenseRecords", expenses.size());
        response.put("expensesByCategory", categoryTotals);
        response.put("records", records);

        return response;
    }
}
