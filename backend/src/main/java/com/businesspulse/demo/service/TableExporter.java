package com.businesspulse.demo.service;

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
import org.springframework.web.server.ResponseStatusException;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

// Writes a table as CSV or PDF. Used by all report downloads.
final class TableExporter {

    private static final Color BLUE = new Color(31, 78, 121);
    private static final Font TITLE =
            FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, BLUE);
    private static final Font NORMAL =
            FontFactory.getFont(FontFactory.HELVETICA, 10);
    private static final Font CELL =
            FontFactory.getFont(FontFactory.HELVETICA, 8);
    private static final Font TABLE_HEADER =
            FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.WHITE);

    private TableExporter() {
    }

    static byte[] export(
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

    private static byte[] createCsv(List<String> headers, List<List<Object>> rows) {

        StringBuilder csv = new StringBuilder("\uFEFF");

        csv.append(headers.stream()
                .map(TableExporter::csvCell)
                .collect(Collectors.joining(","))).append("\r\n");

        for (List<Object> row : rows) {
            csv.append(row.stream()
                    .map(TableExporter::csvCell)
                    .collect(Collectors.joining(","))).append("\r\n");
        }

        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String csvCell(Object value) {

        String text = value == null ? "" : value.toString();

        // Stop Excel from running typed text such as "=1+1" as a formula
        if (value instanceof String && text.matches("(?s)[=+\\-@].*")) {
            text = "'" + text;
        }

        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    private static byte[] createPdf(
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

    private static PdfPTable createTable(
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
