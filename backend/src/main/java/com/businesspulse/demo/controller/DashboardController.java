
package com.businesspulse.demo.controller;

import com.businesspulse.demo.entity.Product;
import com.businesspulse.demo.entity.SalesOrder;
import com.businesspulse.demo.repository.EmployeeRepository;
import com.businesspulse.demo.repository.ProductRepository;
import com.businesspulse.demo.repository.SalesOrderRepository;

import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.List;
import java.util.LinkedHashMap;

@RestController
@RequestMapping("/api/dashboard")
@CrossOrigin(origins = "http://localhost:5173")
public class DashboardController {

    private final EmployeeRepository employeeRepository;
    private final SalesOrderRepository salesOrderRepository;
    private final ProductRepository productRepository;

    public DashboardController(
            EmployeeRepository employeeRepository,
            SalesOrderRepository salesOrderRepository,
            ProductRepository productRepository
    ) {
        this.employeeRepository = employeeRepository;
        this.salesOrderRepository = salesOrderRepository;
        this.productRepository = productRepository;
    }

    @GetMapping("/summary")
    public Map<String, Object> getDashboardSummary() {

        Map<String, Long> departmentBreakdown = new LinkedHashMap<>();

        List<Object[]> departmentResults =
                employeeRepository.countEmployeesByDepartment();

        for (Object[] row : departmentResults) {
            departmentBreakdown.put(
                    (String) row[0],
                    ((Number) row[1]).longValue()
            );
        }

        Double totalSalary =
                employeeRepository.getTotalSalaryExpenditure();

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("totalEmployees", employeeRepository.count());
        response.put("totalDepartments", departmentBreakdown.size());
        response.put("departmentBreakdown", departmentBreakdown);
        response.put("totalSalaryExpenditure", totalSalary);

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
}
