package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.ReportTable;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class ReportExportService {

    private final BusinessReportService reportService;

    public ReportExportService(BusinessReportService reportService) {
        this.reportService = reportService;
    }

    public byte[] export(
            String format, String type, LocalDate from, LocalDate to,
            String status, String search) {

        ReportTable report = reportService.getReport(
                type, from, to, status, search);

        List<String> details = new ArrayList<>();

        if (!"stock-valuation".equalsIgnoreCase(type)) {
            details.add("Period: " + (from == null ? "Beginning" : from)
                    + " to " + (to == null ? "Latest" : to));
        }
        if (status != null && !status.isBlank()) {
            details.add("Status: " + status);
        }
        if (search != null && !search.isBlank()) {
            details.add("Search: " + search.trim());
        }
        report.summary().forEach(item -> details.add(item.label() + ": "
                + ("money".equals(item.type()) ? "PKR " : "")
                + item.value()));

        // Rows may hold empty values, for example an unknown cost
        List<List<Object>> rows = new ArrayList<>();
        for (Map<String, Object> record : report.records()) {
            List<Object> values = new ArrayList<>();
            report.columns().forEach(
                    column -> values.add(record.get(column.key())));
            rows.add(values);
        }

        float[] widths = new float[report.columns().size()];
        for (int i = 0; i < widths.length; i++) {
            widths[i] = "text".equals(report.columns().get(i).type()) ? 2f : 1.3f;
        }

        return TableExporter.export(
                format, report.title(), details,
                report.columns().stream().map(ReportTable.Column::label).toList(),
                widths, rows);
    }
}
