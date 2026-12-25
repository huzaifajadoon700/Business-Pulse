package com.businesspulse.demo.dto;

import java.util.List;
import java.util.Map;

// One shape for every report, so the screen, CSV and PDF always match.
public record ReportTable(
        String title,
        List<Column> columns,
        List<Summary> summary,
        List<Map<String, Object>> records
) {

    // type is text, date, number or money
    public record Column(String key, String label, String type) {
    }

    public record Summary(String label, Object value, String type) {
    }
}
