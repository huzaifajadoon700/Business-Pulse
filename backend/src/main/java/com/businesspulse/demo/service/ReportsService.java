
package com.businesspulse.demo.service;

import com.businesspulse.demo.repository.SalesOrderRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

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

        return salesOrderRepository.countOrdersByStatus()
                .stream()
                .map(row -> Map.<String, Object>of(
                        "status", row[0],
                        "count", row[1]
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
