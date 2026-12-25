package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.CashFlowResponse;
import com.businesspulse.demo.dto.ReportTable;
import com.businesspulse.demo.entity.Customer;
import com.businesspulse.demo.entity.Invoice;
import com.businesspulse.demo.entity.Payroll;
import com.businesspulse.demo.entity.SalesOrder;
import com.businesspulse.demo.repository.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BusinessReportServiceTest {

    private static final LocalDate FROM = LocalDate.of(2026, 12, 10);
    private static final LocalDate TO = LocalDate.of(2026, 12, 20);

    @Mock
    private SalesOrderRepository salesOrderRepository;

    @Mock
    private PurchaseOrderRepository purchaseOrderRepository;

    @Mock
    private ExpenseRepository expenseRepository;

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private PayrollRepository payrollRepository;

    @Mock
    private AccountingReportService accountingReportService;

    @Mock
    private InventoryReportService inventoryReportService;

    @InjectMocks
    private BusinessReportService reportService;

    private BigDecimal money(String value) {
        return new BigDecimal(value);
    }

    private Object summary(ReportTable report, String label) {
        return report.summary().stream()
                .filter(item -> item.label().equals(label))
                .findFirst().orElseThrow().value();
    }

    private Invoice invoice(String number, String orderStatus, String status,
                            LocalDate due, String total, String balance) {
        Customer customer = new Customer();
        customer.setName("Sara");
        SalesOrder order = new SalesOrder();
        order.setStatus(orderStatus);
        Invoice invoice = new Invoice();
        invoice.setInvoiceNumber(number);
        invoice.setSalesOrder(order);
        invoice.setCustomer(customer);
        invoice.setInvoiceDate(FROM);
        invoice.setDueDate(due);
        invoice.setPaymentStatus(status);
        invoice.setGrandTotal(money(total));
        invoice.setPaidAmount(money(total).subtract(money(balance)));
        invoice.setBalance(money(balance));
        return invoice;
    }

    private void givenInvoices() {
        LocalDate past = LocalDate.now().minusDays(3);
        LocalDate future = LocalDate.now().plusDays(3);
        when(invoiceRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(
                invoice("=A", "Completed", "UNPAID", past, "100.00", "100.00"),
                invoice("B", "Completed", "PARTIALLY_PAID", future, "200.00", "50.00"),
                // Cancelled order whose invoice was never closed
                invoice("C", "Cancelled", "UNPAID", past, "999.00", "999.00")));
    }

    @Test
    void invoiceTotalsLeaveOutCancelledOrders() {
        givenInvoices();

        ReportTable report = reportService.getReport(
                "invoices", null, null, null, null);

        assertEquals(3, report.records().size());
        assertEquals(money("300.00"), summary(report, "Invoiced"));
        assertEquals(money("150.00"), summary(report, "Unpaid"));
        assertEquals("Overdue", report.records().get(0).get("status"));
        assertEquals("Cancelled", report.records().get(2).get("status"));
    }

    @Test
    void statusAndSearchFiltersChangeRowsAndTotals() {
        givenInvoices();

        ReportTable overdue = reportService.getReport(
                "invoices", null, null, "OVERDUE", null);
        assertEquals(1, overdue.records().size());
        assertEquals(money("100.00"), summary(overdue, "Unpaid"));

        ReportTable found = reportService.getReport(
                "invoices", null, null, "PARTIALLY_PAID", "sar");
        assertEquals("B", found.records().get(0).get("number"));

        assertTrue(reportService.getReport(
                "invoices", TO, null, null, null).records().isEmpty());
    }

    @Test
    void payrollMonthIsIncludedWhenItOverlapsTheRange() {
        Payroll december = payroll(12);
        when(payrollRepository.findByPeriod(null, null))
                .thenReturn(List.of(december, payroll(11)));

        ReportTable report = reportService.getReport(
                "payroll", FROM, TO, null, null);

        assertEquals(1, report.records().size());
        assertEquals("2026-12", report.records().get(0).get("month"));
        assertEquals(money("500.00"), summary(report, "Unpaid"));
    }

    private Payroll payroll(int month) {
        Payroll payroll = new Payroll();
        payroll.setEmployeeName("Ali");
        payroll.setDepartmentName("IT");
        payroll.setPayYear(2026);
        payroll.setPayMonth(month);
        payroll.setNetSalary(money("500.00"));
        payroll.setPaidAmount(money("0.00"));
        return payroll;
    }

    @Test
    void filteredCashFlowHidesBalances() {
        when(accountingReportService.getCashFlow(null, null)).thenReturn(
                new CashFlowResponse(
                        money("10.00"), money("30.00"), money("5.00"),
                        money("25.00"), money("35.00"), List.of(), List.of(
                        entry("LOAN_RECEIVED", "30.00"),
                        entry("EXPENSE", "-5.00"))));

        ReportTable all = reportService.getReport(
                "cash-flow", null, null, null, null);
        assertEquals(money("35.00"), summary(all, "Closing Balance"));

        ReportTable out = reportService.getReport(
                "cash-flow", null, null, "OUT", null);
        assertEquals(money("5.00"), summary(out, "Money Out"));
        assertEquals(money("-5.00"), summary(out, "Net Change"));
        assertEquals("Expense", out.records().get(0).get("type"));
        assertEquals(3, out.summary().size());
    }

    private CashFlowResponse.Entry entry(String source, String amount) {
        return new CashFlowResponse.Entry(
                source, 1L, FROM, "d", "Cash", null, money(amount));
    }

    @Test
    void invalidRequestsAreRejected() {
        assertThrows(ResponseStatusException.class, () ->
                reportService.getReport("nope", null, null, null, null));
        assertThrows(ResponseStatusException.class, () ->
                reportService.getReport("sales", TO, FROM, null, null));
        assertTrue(reportService.isAdminOnly("Payroll"));
        assertFalse(reportService.isAdminOnly("sales"));
    }

    @Test
    void exportsMatchTheReport() {
        givenInvoices();
        ReportExportService exportService =
                new ReportExportService(reportService);

        String csv = new String(exportService.export(
                "csv", "invoices", null, null, null, null),
                StandardCharsets.UTF_8);
        assertTrue(csv.contains("\"Invoice\",\"Invoice Date\""));
        assertTrue(csv.contains("\"'=A\""));

        byte[] pdf = exportService.export(
                "pdf", "invoices", null, null, "OVERDUE", "sara");
        assertEquals("%PDF", new String(pdf, 0, 4, StandardCharsets.US_ASCII));

        assertThrows(ResponseStatusException.class, () ->
                exportService.export("xls", "invoices", null, null, null, null));
    }
}
