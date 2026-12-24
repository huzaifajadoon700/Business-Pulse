
package com.businesspulse.demo.controller;

import com.businesspulse.demo.entity.Product;
import com.businesspulse.demo.entity.SalesOrder;
import com.businesspulse.demo.entity.PurchaseOrder;

import com.businesspulse.demo.repository.EmployeeRepository;
import com.businesspulse.demo.repository.ProductRepository;
import com.businesspulse.demo.repository.SalesOrderRepository;
import com.businesspulse.demo.repository.PurchaseOrderRepository;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.List;
import java.util.LinkedHashMap;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
@RestController
@RequestMapping("/api/dashboard")
@CrossOrigin(origins = "http://localhost:5173")
public class DashboardController {

    private final EmployeeRepository employeeRepository;
    private final SalesOrderRepository salesOrderRepository;
    private final ProductRepository productRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;

    public DashboardController(
            EmployeeRepository employeeRepository,
            SalesOrderRepository salesOrderRepository,
            ProductRepository productRepository,
            PurchaseOrderRepository purchaseOrderRepository
    ) {
        this.employeeRepository = employeeRepository;
        this.salesOrderRepository = salesOrderRepository;
        this.productRepository = productRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
    }

    @GetMapping("/summary")
    public Map<String, Object> getDashboardSummary(Authentication authentication) {

        Map<String, Long> departmentBreakdown = new LinkedHashMap<>();

        List<Object[]> departmentResults =
                employeeRepository.countEmployeesByDepartment();

        for (Object[] row : departmentResults) {
            departmentBreakdown.put(
                    (String) row[0],
                    ((Number) row[1]).longValue()
            );
        }

        BigDecimal totalSalary =
                employeeRepository.getTotalSalaryExpenditure();

        Map<String, Object> response = new LinkedHashMap<>();

        // Employee statistics
        response.put("totalEmployees", employeeRepository.count());
        response.put("totalDepartments", departmentBreakdown.size());
        response.put("departmentBreakdown", departmentBreakdown);

        // Salary totals are only shared with admins
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        "ROLE_ADMIN".equals(authority.getAuthority()));

        if (isAdmin) {
            response.put("totalSalaryExpenditure", totalSalary);
        }

        // Sales statistics
        response.put("totalOrders", salesOrderRepository.count());

        response.put(
                "totalOrderValue",
                salesOrderRepository.getTotalOrderValue()
        );

        response.put(
                "totalRevenue",
                salesOrderRepository.getTotalAmountByStatus("Completed")
        );

        response.put(
                "pendingOrders",
                salesOrderRepository.countByStatusIgnoreCase("Pending")
        );

        response.put(
                "completedOrders",
                salesOrderRepository.countByStatusIgnoreCase("Completed")
        );

        // Inventory statistics
        List<Product> lowStockProducts =
                productRepository.findLowStockProducts();

        response.put("lowStockCount", lowStockProducts.size());

        response.put(
                "lowStockProducts",
                lowStockProducts.stream().map(product -> {
                    Map<String, Object> item = new LinkedHashMap<>();

                    item.put("id", product.getId());
                    item.put("name", product.getName());
                    item.put("sku", product.getSku());
                    item.put("stockQuantity", product.getStockQuantity());
                    item.put(
                            "lowStockThreshold",
                            product.getLowStockThreshold()
                    );

                    return item;
                }).toList()
        );

        // Recent sales orders
        List<SalesOrder> recentOrders =
                salesOrderRepository.findTop5ByOrderByOrderDateDescIdDesc();

        response.put(
                "recentOrders",
                recentOrders.stream().map(order -> {
                    Map<String, Object> item = new LinkedHashMap<>();

                    item.put("id", order.getId());
                    item.put(
                            "customerName",
                            order.getCustomer() != null
                                    ? order.getCustomer().getName()
                                    : "Unknown"
                    );
                    item.put("orderDate", order.getOrderDate());
                    item.put("status", order.getStatus());
                    item.put("totalAmount", order.getTotalAmount());
                    item.put(
                            "itemCount",
                            order.getItems() != null
                                    ? order.getItems().size()
                                    : 0
                    );

                    return item;
                }).toList()
        );

        // Purchase statistics
        response.put(
                "totalPurchaseOrders",
                purchaseOrderRepository.count()
        );

        response.put(
                "totalPurchaseValue",
                purchaseOrderRepository.getTotalPurchaseValueExcludingCancelled()
        );

        response.put(
                "orderedPurchaseOrders",
                purchaseOrderRepository.countByStatusIgnoreCase("ORDERED")
        );

        response.put(
                "partiallyReceivedPurchaseOrders",
                purchaseOrderRepository.countByStatusIgnoreCase("PARTIALLY_RECEIVED")
        );

        response.put(
                "receivedPurchaseOrders",
                purchaseOrderRepository.countByStatusIgnoreCase("RECEIVED")
        );

        response.put(
                "cancelledPurchaseOrders",
                purchaseOrderRepository.countByStatusIgnoreCase("CANCELLED")
        );

        // Recent purchases
        List<PurchaseOrder> recentPurchases =
                purchaseOrderRepository.findTop5ByOrderByCreatedAtDescIdDesc();

        response.put(
                "recentPurchases",
                recentPurchases.stream().map(purchase -> {
                    Map<String, Object> item = new LinkedHashMap<>();

                    item.put("id", purchase.getId());
                    item.put(
                            "supplierName",
                            purchase.getSupplier() != null
                                    ? purchase.getSupplier().getName()
                                    : "Unknown"
                    );
                    item.put("status", purchase.getStatus());
                    item.put("totalAmount", purchase.getTotalAmount());
                    item.put("createdAt", purchase.getCreatedAt());
                    item.put(
                            "itemCount",
                            purchase.getItems() != null
                                    ? purchase.getItems().size()
                                    : 0
                    );

                    return item;
                }).toList()
        );

        return response;
    }

    @GetMapping("/salary-by-department")
    public List<Map<String, Object>> getSalaryByDepartment() {

        List<Object[]> results =
                employeeRepository.getSalaryByDepartment();

        return results.stream().map(row -> {
            Map<String, Object> item = new LinkedHashMap<>();

            item.put("department", row[0]);
            item.put("totalSalary", row[1]);

            return item;
        }).toList();
    }
    @GetMapping("/monthly-performance")
    public ResponseEntity<List<Map<String, Object>>> getMonthlyPerformance() {

        Map<String, BigDecimal> salesMap = new HashMap<>();
        Map<String, BigDecimal> purchasesMap = new HashMap<>();

        for (Object[] row : salesOrderRepository.getMonthlySalesRevenue()) {
            salesMap.put(
                    row[0].toString(),
                    new BigDecimal(row[1].toString())
            );
        }

        for (Object[] row : purchaseOrderRepository.getMonthlyPurchaseExpenses()) {
            purchasesMap.put(
                    row[0].toString(),
                    new BigDecimal(row[1].toString())
            );
        }

        List<Map<String, Object>> result = new ArrayList<>();

        YearMonth currentMonth = YearMonth.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM");

        for (int i = 5; i >= 0; i--) {

            YearMonth month = currentMonth.minusMonths(i);
            String monthKey = month.format(formatter);

            Map<String, Object> data = new HashMap<>();

            data.put("month", monthKey);
            data.put("sales", salesMap.getOrDefault(monthKey, BigDecimal.ZERO));
            data.put("purchases", purchasesMap.getOrDefault(monthKey, BigDecimal.ZERO));

            result.add(data);
        }

        return ResponseEntity.ok(result);
    }
    @GetMapping("/top-customers")
    public ResponseEntity<List<Map<String, Object>>> getTopCustomers() {

        List<Object[]> rows = salesOrderRepository.getTopCustomersByOrderValue();

        List<Map<String, Object>> result = new ArrayList<>();

        for (Object[] row : rows) {
            Map<String, Object> customer = new HashMap<>();

            customer.put("customerId", row[0]);
            customer.put("customerName", row[1]);
            customer.put("email", row[2]);
            customer.put("totalOrders", row[3]);
            customer.put("totalSpent", row[4]);

            result.add(customer);
        }

        return ResponseEntity.ok(result.stream().limit(5).toList());
    }
    @GetMapping("/best-selling-products")
    public ResponseEntity<List<Map<String, Object>>> getBestSellingProducts() {

        List<Object[]> rows =
                salesOrderRepository.getBestSellingProducts();

        List<Map<String, Object>> result = new ArrayList<>();

        for (Object[] row : rows) {
            Map<String, Object> product = new HashMap<>();

            product.put("productId", row[0]);
            product.put("productName", row[1]);
            product.put("sku", row[2]);
            product.put("unitsSold", row[3]);
            product.put("revenue", row[4]);

            result.add(product);
        }

        return ResponseEntity.ok(result.stream().limit(5).toList());
    }
}
