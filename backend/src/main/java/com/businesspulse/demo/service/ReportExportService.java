
package com.businesspulse.demo.service;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class ReportExportService {

    private final ReportsService reportsService;

    public ReportExportService(ReportsService reportsService) {
        this.reportsService = reportsService;
    }

    private Map<String, Object> getReport(
            String type, LocalDate from, LocalDate to) {

        return switch (type.toLowerCase()) {
            case "sales" -> reportsService.getSalesReport(from, to);
            case "purchases" -> reportsService.getPurchaseReport(from, to);
            case "expenses" -> reportsService.getExpenseReport(from, to);
            default -> throw new IllegalArgumentException(
                    "Unsupported report type: " + type
            );
        };
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> getRecords(
            Map<String, Object> report) {

        return (List<Map<String, Object>>) report.get("records");
    }

    public byte[] generateCsv(
            String type, LocalDate from, LocalDate to) {

        Map<String, Object> report = getReport(type, from, to);
        List<Map<String, Object>> records = getRecords(report);

        StringBuilder csv = new StringBuilder("\uFEFF");

        if (records.isEmpty()) {
            csv.append("No records available for selected date range");
            return csv.toString().getBytes(StandardCharsets.UTF_8);
        }

        List<String> headers = records.get(0).keySet()
                .stream()
                .toList();

        csv.append(String.join(",",
                headers.stream().map(this::escapeCsv).toList()
        )).append("\r\n");

        for (Map<String, Object> record : records) {

            List<String> values = headers.stream()
                    .map(header -> escapeCsv(
                            String.valueOf(record.getOrDefault(header, ""))
                    ))
                    .toList();

            csv.append(String.join(",", values)).append("\r\n");
        }

        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String escapeCsv(String value) {

        if (value == null || "null".equals(value)) {
            value = "";
        }

        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    public byte[] generatePdf(
            String type, LocalDate from, LocalDate to) {

        Map<String, Object> report = getReport(type, from, to);
        List<Map<String, Object>> records = getRecords(report);

        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            Document document = new Document();
            PdfWriter.getInstance(document, output);

            document.open();

            Font titleFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD, 18
            );

            Font headingFont = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD, 12
            );

            document.add(new Paragraph(
                    type.toUpperCase() + " REPORT", titleFont
            ));

            document.add(new Paragraph(
                    "Period: "
                            + (from != null ? from : "All")
                            + " to "
                            + (to != null ? to : "All")
            ));

            document.add(new Paragraph(" "));

            for (Map.Entry<String, Object> entry : report.entrySet()) {

                if (!"records".equals(entry.getKey())) {
                    document.add(new Paragraph(
                            entry.getKey() + ": "
                                    + String.valueOf(entry.getValue()),
                            headingFont
                    ));
                }
            }

            document.add(new Paragraph(" "));
            document.add(new Paragraph("Report Details", headingFont));
            document.add(new Paragraph(" "));

            if (records.isEmpty()) {

                document.add(new Paragraph(
                        "No records available for selected date range."
                ));

            } else {

                int index = 1;

                for (Map<String, Object> record : records) {

                    document.add(new Paragraph(
                            "Record #" + index++, headingFont
                    ));

                    PdfPTable table = new PdfPTable(2);
                    table.setWidthPercentage(100);
                    table.setWidths(new float[]{1.2f, 2.8f});

                    for (Map.Entry<String, Object> entry
                            : record.entrySet()) {

                        PdfPCell keyCell = new PdfPCell(
                                new Phrase(entry.getKey())
                        );

                        PdfPCell valueCell = new PdfPCell(
                                new Phrase(
                                        String.valueOf(entry.getValue())
                                )
                        );

                        table.addCell(keyCell);
                        table.addCell(valueCell);
                    }

                    document.add(table);
                    document.add(new Paragraph(" "));
                }
            }

            document.close();

            return output.toByteArray();

        } catch (DocumentException | IOException exception) {
            throw new IllegalStateException(
                    "Unable to generate PDF report", exception
            );
        }
    }
}
