
package com.businesspulse.demo.controller;

import com.businesspulse.demo.service.ReportsService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
@CrossOrigin(origins = "http://localhost:5173")
public class ReportsController {

    private final ReportsService reportsService;

    public ReportsController(ReportsService reportsService) {
        this.reportsService = reportsService;
    }

    @GetMapping("/summary")
    public Map<String, Object> getSummary() {
        return reportsService.getSummary();
    }

    @GetMapping("/orders-by-status")
    public List<Map<String, Object>> getOrdersByStatus() {
        return reportsService.getOrdersByStatus();
    }

    @GetMapping("/top-customers")
    public List<Map<String, Object>> getTopCustomers() {
        return reportsService.getTopCustomers();
    }

    @GetMapping("/monthly-orders")
    public List<Map<String, Object>> getMonthlyOrderTrends() {
        return reportsService.getMonthlyOrderTrends();
    }
}
