
package com.businesspulse.demo.controller;

import com.businesspulse.demo.service.ReportsService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
@CrossOrigin(origins = "http://localhost:5173")
@Tag(name = "Reports & Analytics", description = "Business reports and sales analytics APIs.")
public class ReportsController {

    private final ReportsService reportsService;

    public ReportsController(ReportsService reportsService) {
        this.reportsService = reportsService;
    }

    @GetMapping("/summary")
    @Operation(
            summary = "Get report summary",
            description = "Returns overall order and revenue statistics."
    )
    @ApiResponse(responseCode = "200", description = "Report summary retrieved successfully")
    public Map<String, Object> getSummary() {
        return reportsService.getSummary();
    }

    @GetMapping("/orders-by-status")
    @Operation(
            summary = "Get orders by status",
            description = "Returns order counts grouped by their statuses."
    )
    @ApiResponse(responseCode = "200", description = "Order status report retrieved successfully")
    public List<Map<String, Object>> getOrdersByStatus() {
        return reportsService.getOrdersByStatus();
    }

    @GetMapping("/top-customers")
    @Operation(
            summary = "Get top customers",
            description = "Returns customers ranked by their order value."
    )
    @ApiResponse(responseCode = "200", description = "Top customers retrieved successfully")
    public List<Map<String, Object>> getTopCustomers() {
        return reportsService.getTopCustomers();
    }

    @GetMapping("/monthly-orders")
    @Operation(
            summary = "Get monthly order trends",
            description = "Returns monthly order statistics for business trend analysis."
    )
    @ApiResponse(responseCode = "200", description = "Monthly order trends retrieved successfully")
    public List<Map<String, Object>> getMonthlyOrderTrends() {
        return reportsService.getMonthlyOrderTrends();
    }
}
