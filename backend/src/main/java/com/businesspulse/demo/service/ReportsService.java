
package com.businesspulse.demo.service;

import com.businesspulse.demo.repository.SalesOrderRepository;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

@Service
public class ReportsService {

    private final SalesOrderRepository salesOrderRepository;

    public ReportsService(SalesOrderRepository salesOrderRepository) {
        this.salesOrderRepository = salesOrderRepository;
    }

    // Overall order statistics
    public Map<String, Object> getSummary() {

        long totalOrders = salesOrderRepository.count();

        BigDecimal totalOrderValue =
                salesOrderRepository.getTotalOrderValue();

        BigDecimal totalRevenue =
                salesOrderRepository.getTotalAmountByStatus("Completed");

        return Map.of(
                "totalOrders", totalOrders,
                "totalOrderValue", totalOrderValue,
                "totalRevenue", totalRevenue
        );
    }

    // Orders grouped by status
    public List<Map<String, Object>> getOrdersByStatus() {

        Map<String, Long> statusCounts = new LinkedHashMap<>();

        // Include statuses even when their count is zero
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

    // Top customers by order value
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

    // Monthly order trends
    public List<Map<String, Object>> getMonthlyOrderTrends() {

        return salesOrderRepository.getMonthlyOrderCounts()
                .stream()
                .map(row -> Map.<String, Object>of(
                        "month", row[0],
                        "total", row[1]
                ))
                .toList();
    }
}
