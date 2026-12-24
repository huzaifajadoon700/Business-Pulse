package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.StockMovementReportResponse;
import com.businesspulse.demo.dto.StockValuationResponse;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class InventoryExportService {

    private static final Color BLUE = new Color(31, 78, 121);
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final Font TITLE =
            FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, BLUE);
    private static final Font NORMAL =
            FontFactory.getFont(FontFactory.HELVETICA, 10);
    private static final Font CELL =
            FontFactory.getFont(FontFactory.HELVETICA, 8);
    private static final Font TABLE_HEADER =
            FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.WHITE);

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

        return export(format, "Stock Valuation", List.of(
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

        return export(format, "Stock Movement Report", List.of(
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

    private byte[] export(
            String format, String title, List<String> details,
            List<String> headers, float[] widths, List<List<Object>> rows) {

        if ("csv".equalsIgnoreCase(format)) {
            return createCsv(headers, rows);
        }

        if ("pdf".equalsIgnoreCase(format)) {
            return createPdf(title, details, headers, widths, rows);
        }

        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Supported formats are csv and pdf");
    }

    private byte[] createCsv(List<String> headers, List<List<Object>> rows) {

        StringBuilder csv = new StringBuilder("\uFEFF");

        csv.append(headers.stream()
                .map(this::csvCell)
                .collect(Collectors.joining(","))).append("\r\n");

        for (List<Object> row : rows) {
            csv.append(row.stream()
                    .map(this::csvCell)
                    .collect(Collectors.joining(","))).append("\r\n");
        }

        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String csvCell(Object value) {

        String text = value == null ? "" : value.toString();

        // Stop Excel from running typed text such as "=1+1" as a formula
        if (value instanceof String && text.matches("(?s)[=+\\-@].*")) {
            text = "'" + text;
        }

        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    private byte[] createPdf(
            String title, List<String> details,
            List<String> headers, float[] widths, List<List<Object>> rows) {

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4.rotate(), 28, 28, 28, 28);
        PdfWriter.getInstance(document, output);
        document.open();

        document.add(new Paragraph(title, TITLE));
        details.forEach(detail -> document.add(new Paragraph(detail, NORMAL)));

        if (rows.isEmpty()) {
            document.add(new Paragraph("No records found.", NORMAL));
        } else {
            document.add(createTable(headers, widths, rows));
        }

        document.close();
        return output.toByteArray();
    }

    private PdfPTable createTable(
            List<String> headers, float[] widths, List<List<Object>> rows) {

        PdfPTable table = new PdfPTable(widths);
        table.setWidthPercentage(100);
        table.setSpacingBefore(14);
        table.setHeaderRows(1);

        for (String header : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(header, TABLE_HEADER));
            cell.setBackgroundColor(BLUE);
            cell.setPadding(5);
            table.addCell(cell);
        }

        for (List<Object> row : rows) {
            for (Object value : row) {
                PdfPCell cell = new PdfPCell(new Phrase(
                        value == null ? "-" : value.toString(), CELL));
                cell.setPadding(4);
                cell.setHorizontalAlignment(value instanceof Number
                        ? Element.ALIGN_RIGHT
                        : Element.ALIGN_LEFT);
                table.addCell(cell);
            }
        }

        return table;
    }
}
