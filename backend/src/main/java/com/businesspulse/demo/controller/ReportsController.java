
package com.businesspulse.demo.controller;

import com.businesspulse.demo.service.ReportExportService;
import com.businesspulse.demo.service.ReportsService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import java.time.LocalDate;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.format.annotation.DateTimeFormat;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
@CrossOrigin(origins = "http://localhost:5173")
@Tag(name = "Reports & Analytics", description = "Business reports and sales analytics APIs.")
public class ReportsController {

    private final ReportsService reportsService;
    private final ReportExportService reportExportService;
    public ReportsController(
            ReportsService reportsService,
            ReportExportService reportExportService) {

        this.reportsService = reportsService;
        this.reportExportService = reportExportService;
    }
    @GetMapping("/{type}/export")
    public ResponseEntity<byte[]> exportReport(
            @PathVariable String type,

            @RequestParam(defaultValue = "csv")
            String format,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate from,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate to) {

        validateDateRange(from, to);

        if (!List.of("sales", "purchases", "expenses")
                .contains(type.toLowerCase())) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND,
                    "Invalid report type"
            );
        }

        byte[] file;
        String contentType;
        String extension;

        if ("csv".equalsIgnoreCase(format)) {

            file = reportExportService.generateCsv(type, from, to);
            contentType = "text/csv";
            extension = "csv";

        } else if ("pdf".equalsIgnoreCase(format)) {

            file = reportExportService.generatePdf(type, from, to);
            contentType = "application/pdf";
            extension = "pdf";

        } else {

            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "Supported formats are csv and pdf"
            );
        }

        String filename = type.toLowerCase() + "-report." + extension;

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + filename + "\""
                )
                .contentType(MediaType.parseMediaType(contentType))
                .body(file);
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

    @GetMapping("/sales")
    public Map<String, Object> getSalesReport(
            @RequestParam(required = false)
            @org.springframework.format.annotation.DateTimeFormat(
                    iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE
            ) LocalDate from,

            @RequestParam(required = false)
            @org.springframework.format.annotation.DateTimeFormat(
                    iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE
            ) LocalDate to) {

        validateDateRange(from, to);
        return reportsService.getSalesReport(from, to);
    }

    @GetMapping("/purchases")
    public Map<String, Object> getPurchaseReport(
            @RequestParam(required = false)
            @org.springframework.format.annotation.DateTimeFormat(
                    iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE
            ) LocalDate from,

            @RequestParam(required = false)
            @org.springframework.format.annotation.DateTimeFormat(
                    iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE
            ) LocalDate to) {

        validateDateRange(from, to);
        return reportsService.getPurchaseReport(from, to);
    }

    @GetMapping("/expenses")
    public Map<String, Object> getExpenseReport(
            @RequestParam(required = false)
            @org.springframework.format.annotation.DateTimeFormat(
                    iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE
            ) LocalDate from,

            @RequestParam(required = false)
            @org.springframework.format.annotation.DateTimeFormat(
                    iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE
            ) LocalDate to) {

        validateDateRange(from, to);
        return reportsService.getExpenseReport(from, to);
    }

    private void validateDateRange(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "From date cannot be after to date"
            );
        }
    }

}
