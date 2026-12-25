package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.StockMovementReportResponse;
import com.businesspulse.demo.dto.StockValuationResponse;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Service
public class InventoryExportService {

    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final InventoryReportService reportService;

    public InventoryExportService(InventoryReportService reportService) {
        this.reportService = reportService;
    }

    public byte[] exportValuation(String format) {

        StockValuationResponse report = reportService.getValuation();

        List<String> headers = List.of(
                "Product", "SKU", "Category", "Stock", "Average Cost",
                "Selling Price", "Stock Value (Cost)",
                "Stock Value (Selling)", "Possible Profit");

        List<List<Object>> rows = report.items().stream()
                .map(item -> row(
                        item.name(), item.sku(), item.category(),
                        item.stockQuantity(), item.averageCost(), item.price(),
                        item.costValue(), item.retailValue(),
                        item.potentialProfit()))
                .toList();

        return TableExporter.export(format, "Stock Valuation", List.of(
                "Date: " + LocalDate.now(),
                "Stock value at cost: PKR " + report.costValue(),
                "Stock value at selling price: PKR " + report.retailValue(),
                "Products without a cost price: " + report.productsWithoutCost()
        ), headers, new float[]{2.4f, 1.4f, 1.5f, .8f, 1.2f, 1.2f, 1.4f, 1.4f, 1.3f},
                rows);
    }

    public byte[] exportMovements(
            String format, LocalDate from, LocalDate to,
            String type, Long productId) {

        StockMovementReportResponse report =
                reportService.getMovementReport(from, to, type, productId);

        List<String> headers = List.of(
                "Date", "Product", "SKU", "Type", "Before", "Change",
                "After", "Unit Cost", "Value", "Reason");

        List<List<Object>> rows = report.movements().stream()
                .map(movement -> row(
                        movement.createdAt().format(DATE_TIME),
                        movement.productName(), movement.sku(),
                        movement.type(), movement.previousQuantity(),
                        movement.quantityChange(), movement.newQuantity(),
                        movement.unitCost(), movement.totalValue(),
                        movement.reason()))
                .toList();

        return TableExporter.export(format, "Stock Movement Report", List.of(
                "Period: " + (from == null ? "Beginning" : from)
                        + " to " + (to == null ? "Today" : to),
                "Units in: " + report.unitsIn()
                        + "   Units out: " + report.unitsOut()
                        + "   Net change: " + report.netChange()
        ), headers, new float[]{1.5f, 2f, 1.3f, 1.3f, .7f, .8f, .7f, 1.1f, 1.3f, 3f},
                rows);
    }

    // List.of does not accept the empty (null) values a report can contain
    private List<Object> row(Object... values) {
        return new ArrayList<>(Arrays.asList(values));
    }
}
