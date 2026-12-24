package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.PayrollResponse;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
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
import java.math.BigDecimal;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.Locale;

@Service
public class PayslipPdfService {

    private static final Color BLUE = new Color(31, 78, 121);

    private static final Font TITLE =
            FontFactory.getFont(FontFactory.HELVETICA_BOLD, 22, BLUE);
    private static final Font HEADING =
            FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11);
    private static final Font NORMAL =
            FontFactory.getFont(FontFactory.HELVETICA, 10);
    private static final Font TABLE_HEADER =
            FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);

    private final PayrollService payrollService;

    public PayslipPdfService(PayrollService payrollService) {
        this.payrollService = payrollService;
    }

    public byte[] generatePayslip(Long payrollId) {

        PayrollResponse payroll = payrollService.getPayroll(payrollId);

        if ("DRAFT".equals(payroll.status())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Process the payroll before downloading a payslip");
        }

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Document document = new Document();
        PdfWriter.getInstance(document, output);
        document.open();

        Paragraph title = new Paragraph("PAYSLIP", TITLE);
        title.setAlignment(Element.ALIGN_CENTER);
        document.add(title);

        String period = Month.of(payroll.month())
                .getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                + " " + payroll.year();

        Paragraph subtitle = new Paragraph("BusinessPulse - " + period, NORMAL);
        subtitle.setAlignment(Element.ALIGN_CENTER);
        subtitle.setSpacingAfter(20);
        document.add(subtitle);

        PdfPTable info = table(1, 1);
        addPlain(info, "Employee: " + payroll.employeeName());
        addPlain(info, "Employee ID: " + payroll.employeeId());
        addPlain(info, "Department: " + payroll.departmentName());
        addPlain(info, "Status: " + statusLabel(payroll));
        info.setSpacingAfter(18);
        document.add(info);

        PdfPTable salary = table(3, 2);
        addHeader(salary, "Description");
        addHeader(salary, "Amount (PKR)");
        addRow(salary, "Basic Salary", payroll.basicSalary(), NORMAL);
        addRow(salary, "Allowances", payroll.allowances(), NORMAL);
        addRow(salary, "Bonuses", payroll.bonuses(), NORMAL);
        addRow(salary, "Deductions", payroll.deductions().negate(), NORMAL);
        addRow(salary, "Net Salary", payroll.netSalary(), HEADING);
        addRow(salary, "Paid", payroll.paidAmount(), NORMAL);
        addRow(salary, "Outstanding", payroll.balance(), HEADING);
        document.add(salary);

        if (!payroll.payments().isEmpty()) {

            Paragraph heading = new Paragraph("Payments", HEADING);
            heading.setSpacingBefore(18);
            heading.setSpacingAfter(8);
            document.add(heading);

            PdfPTable payments = table(2, 2, 3, 2);
            addHeader(payments, "Date");
            addHeader(payments, "Method");
            addHeader(payments, "Reference");
            addHeader(payments, "Amount (PKR)");

            for (PayrollResponse.Payment payment : payroll.payments()) {
                String reference = payment.referenceNumber();

                addCell(payments, payment.paymentDate().toString());
                addCell(payments, payment.paymentMethod());
                addCell(payments, reference == null || reference.isBlank()
                        ? "-"
                        : reference);
                addAmount(payments, payment.amount(), NORMAL);
            }

            document.add(payments);
        }

        if (payroll.notes() != null && !payroll.notes().isBlank()) {
            Paragraph notes = new Paragraph("Notes: " + payroll.notes(), NORMAL);
            notes.setSpacingBefore(15);
            document.add(notes);
        }

        document.close();
        return output.toByteArray();
    }

    private String statusLabel(PayrollResponse payroll) {
        if ("PAID".equals(payroll.status())) return "Paid";
        return payroll.paidAmount().signum() > 0 ? "Partially paid" : "Unpaid";
    }

    private PdfPTable table(float... widths) {
        PdfPTable table = new PdfPTable(widths);
        table.setWidthPercentage(100);
        return table;
    }

    private void addPlain(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, NORMAL));
        cell.setBorder(PdfPCell.NO_BORDER);
        cell.setPadding(4);
        table.addCell(cell);
    }

    private void addHeader(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, TABLE_HEADER));
        cell.setBackgroundColor(BLUE);
        cell.setPadding(7);
        table.addCell(cell);
    }

    private void addCell(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, NORMAL));
        cell.setPadding(6);
        table.addCell(cell);
    }

    private void addRow(
            PdfPTable table, String label, BigDecimal amount, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(label, font));
        cell.setPadding(6);
        table.addCell(cell);
        addAmount(table, amount, font);
    }

    private void addAmount(PdfPTable table, BigDecimal amount, Font font) {
        PdfPCell cell = new PdfPCell(
                new Phrase(String.format(Locale.ENGLISH, "%,.2f", amount), font));
        cell.setPadding(6);
        cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        table.addCell(cell);
    }
}
