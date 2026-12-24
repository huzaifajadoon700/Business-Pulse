
package com.businesspulse.demo.controller;

import com.businesspulse.demo.dto.AdjustmentAuditResponse;
import com.businesspulse.demo.dto.InventoryAdjustmentRequest;
import com.businesspulse.demo.dto.InventoryAnalyticsResponse;
import com.businesspulse.demo.dto.ProductCostRequest;
import com.businesspulse.demo.dto.ReorderSettingsRequest;
import com.businesspulse.demo.dto.ReorderSuggestionResponse;
import com.businesspulse.demo.dto.StockMovementReportResponse;
import com.businesspulse.demo.dto.StockValuationResponse;
import com.businesspulse.demo.entity.InventoryMovement;
import com.businesspulse.demo.entity.Product;
import com.businesspulse.demo.service.InventoryExportService;
import com.businesspulse.demo.service.InventoryReportService;
import com.businesspulse.demo.service.InventoryService;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/inventory")
@Tag(
        name = "Inventory",
        description = "Inventory adjustment and stock history APIs"
)
public class InventoryController {

    private final InventoryService inventoryService;

    private final InventoryReportService reportService;
    private final InventoryExportService exportService;

    public InventoryController(
            InventoryService inventoryService,
            InventoryReportService reportService,
            InventoryExportService exportService) {
        this.inventoryService = inventoryService;
        this.reportService = reportService;
        this.exportService = exportService;
    }

    @PostMapping("/adjustments")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Adjust product stock")
    public InventoryMovement adjustStock(
            @Valid @RequestBody InventoryAdjustmentRequest request) {

        return inventoryService.adjustStock(request);
    }

    @GetMapping("/products/{productId}/history")
    @Operation(summary = "Get stock history for a product")
    public List<InventoryMovement> getProductHistory(
            @PathVariable Long productId) {

        return inventoryService.getProductHistory(productId);
    }

    @GetMapping("/history")
    @Operation(summary = "Get all inventory movements")
    public List<InventoryMovement> getAllHistory() {
        return inventoryService.getAllHistory();
    }

    @PutMapping("/products/{productId}/reorder-settings")
    @Operation(summary = "Set the reorder level and reorder quantity")
    public Product updateReorderSettings(
            @PathVariable Long productId,
            @Valid @RequestBody ReorderSettingsRequest request) {

        return inventoryService.updateReorderSettings(productId, request);
    }

    @PutMapping("/products/{productId}/cost")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Correct the cost price of a product (admin only)")
    public Product updateCost(
            @PathVariable Long productId,
            @Valid @RequestBody ProductCostRequest request) {

        return inventoryService.updateCost(productId, request);
    }

    @GetMapping("/valuation")
    @Operation(summary = "Get the value of current stock")
    public StockValuationResponse getValuation() {
        return reportService.getValuation();
    }

    @GetMapping("/valuation/export")
    @Operation(summary = "Download the stock valuation as CSV or PDF")
    public ResponseEntity<byte[]> exportValuation(
            @RequestParam(defaultValue = "csv") String format) {

        return download(
                exportService.exportValuation(format),
                "stock-valuation",
                format);
    }

    @GetMapping("/movements")
    @Operation(summary = "Get the stock movement report")
    public StockMovementReportResponse getMovementReport(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Long productId) {

        return reportService.getMovementReport(from, to, type, productId);
    }

    @GetMapping("/movements/export")
    @Operation(summary = "Download the stock movement report as CSV or PDF")
    public ResponseEntity<byte[]> exportMovements(
            @RequestParam(defaultValue = "csv") String format,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Long productId) {

        return download(
                exportService.exportMovements(format, from, to, type, productId),
                "stock-movements",
                format);
    }

    @GetMapping("/adjustments/audit")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "See who adjusted stock and why (admin only)")
    public AdjustmentAuditResponse getAdjustmentAudit(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

        return reportService.getAdjustmentAudit(from, to);
    }

    @GetMapping("/reorder-suggestions")
    @Operation(summary = "Get products to reorder with suggested quantities")
    public List<ReorderSuggestionResponse> getReorderSuggestions() {
        return reportService.getReorderSuggestions();
    }

    @GetMapping("/analytics")
    @Operation(summary = "Get sales speed and stock cover per product")
    public InventoryAnalyticsResponse getAnalytics(
            @RequestParam(defaultValue = "90") int days) {

        return reportService.getAnalytics(days);
    }

    private ResponseEntity<byte[]> download(
            byte[] file, String name, String format) {

        boolean pdf = "pdf".equalsIgnoreCase(format);

        return ResponseEntity.ok()
                .contentType(pdf
                        ? MediaType.APPLICATION_PDF
                        : MediaType.parseMediaType("text/csv"))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + name
                                + (pdf ? ".pdf" : ".csv") + "\""
                )
                .body(file);
    }
}
