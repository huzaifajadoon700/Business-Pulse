
package com.businesspulse.demo.controller;

import com.businesspulse.demo.dto.ReportTable;
import com.businesspulse.demo.service.BusinessReportService;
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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
@CrossOrigin(origins = "http://localhost:5173")
@Tag(name = "Reports & Analytics", description = "Business reports and sales analytics APIs.")
public class ReportsController {

    private final ReportsService reportsService;
    private final ReportExportService reportExportService;
    private final BusinessReportService businessReportService;

    public ReportsController(
            ReportsService reportsService,
            ReportExportService reportExportService,
            BusinessReportService businessReportService) {

        this.businessReportService = businessReportService;

        this.reportsService = reportsService;
        this.reportExportService = reportExportService;
    }
    @GetMapping("/{type}/table")
    @Operation(summary = "Get a filtered report as a table")
    public ReportTable getReportTable(
            @PathVariable String type,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            Authentication authentication) {

        checkAccess(type, authentication);
        return businessReportService.getReport(type, from, to, status, search);
    }

    @GetMapping("/{type}/export")
    @Operation(summary = "Download a filtered report as CSV or PDF")
    public ResponseEntity<byte[]> exportReport(
            @PathVariable String type,
            @RequestParam(defaultValue = "csv") String format,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            Authentication authentication) {

        checkAccess(type, authentication);

        byte[] file = reportExportService.export(
                format, type, from, to, status, search);
        boolean pdf = "pdf".equalsIgnoreCase(format);

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + type.toLowerCase()
                                + "-report." + (pdf ? "pdf" : "csv") + "\""
                )
                .contentType(pdf
                        ? MediaType.APPLICATION_PDF
                        : MediaType.parseMediaType("text/csv"))
                .body(file);
    }

    private void checkAccess(String type, Authentication authentication) {
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        "ROLE_ADMIN".equals(authority.getAuthority()));

        if (!isAdmin && businessReportService.isAdminOnly(type)) {
            throw new AccessDeniedException("Admin access required");
        }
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
