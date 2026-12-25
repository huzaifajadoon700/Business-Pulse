package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.CashFlowResponse;
import com.businesspulse.demo.dto.ProfitAndLossResponse;
import com.businesspulse.demo.dto.ReportTable;
import com.businesspulse.demo.dto.ReportTable.Column;
import com.businesspulse.demo.dto.ReportTable.Summary;
import com.businesspulse.demo.dto.StockValuationResponse;
import com.businesspulse.demo.entity.Expense;
import com.businesspulse.demo.entity.Invoice;
import com.businesspulse.demo.entity.Payroll;
import com.businesspulse.demo.entity.PurchaseOrder;
import com.businesspulse.demo.entity.SalesOrder;
import com.businesspulse.demo.repository.ExpenseRepository;
import com.businesspulse.demo.repository.InvoiceRepository;
import com.businesspulse.demo.repository.PayrollRepository;
import com.businesspulse.demo.repository.PurchaseOrderRepository;
import com.businesspulse.demo.repository.SalesOrderRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

@Service
@Transactional(readOnly = true)
public class BusinessReportService {

    // These reveal salaries or profit
    private static final Set<String> ADMIN_REPORTS =
            Set.of("payroll", "profit-loss", "cash-flow");

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    private final SalesOrderRepository salesOrderRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final ExpenseRepository expenseRepository;
    private final InvoiceRepository invoiceRepository;
    private final PayrollRepository payrollRepository;
    private final AccountingReportService accountingReportService;
    private final InventoryReportService inventoryReportService;

    public BusinessReportService(
            SalesOrderRepository salesOrderRepository,
            PurchaseOrderRepository purchaseOrderRepository,
            ExpenseRepository expenseRepository,
            InvoiceRepository invoiceRepository,
            PayrollRepository payrollRepository,
            AccountingReportService accountingReportService,
            InventoryReportService inventoryReportService) {
        this.salesOrderRepository = salesOrderRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.expenseRepository = expenseRepository;
        this.invoiceRepository = invoiceRepository;
        this.payrollRepository = payrollRepository;
        this.accountingReportService = accountingReportService;
        this.inventoryReportService = inventoryReportService;
    }

    public boolean isAdminOnly(String type) {
        return ADMIN_REPORTS.contains(type.toLowerCase(Locale.ROOT));
    }

    // Filters are applied before totals, so the totals match the rows shown.
    private record Filter(
            LocalDate from, LocalDate to, String status, String search) {

        boolean includes(LocalDate date) {
            return (from == null || !date.isBefore(from))
                    && (to == null || !date.isAfter(to));
        }

        boolean hasStatus(String actual) {
            return status == null || status.isBlank()
                    || status.equalsIgnoreCase(actual);
        }

        boolean matches(Object... values) {
            if (search == null || search.isBlank()) {
                return true;
            }
            String term = search.trim().toLowerCase(Locale.ROOT);
            for (Object value : values) {
                if (value != null && value.toString()
                        .toLowerCase(Locale.ROOT).contains(term)) {
                    return true;
                }
            }
            return false;
        }

        boolean isUsed() {
            return (status != null && !status.isBlank())
                    || (search != null && !search.isBlank());
        }
    }

    public ReportTable getReport(
            String type, LocalDate from, LocalDate to,
            String status, String search) {

        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "From date cannot be after to date");
        }

        Filter filter = new Filter(from, to, status, search);

        return switch (type.toLowerCase(Locale.ROOT)) {
            case "sales" -> sales(filter);
            case "purchases" -> purchases(filter);
            case "expenses" -> expenses(filter);
            case "invoices" -> invoices(filter);
            case "payroll" -> payroll(filter);
            case "profit-loss" -> profitAndLoss(filter);
            case "cash-flow" -> cashFlow(filter);
            case "stock-valuation" -> stockValuation(filter);
            default -> throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Invalid report type");
        };
    }

    private ReportTable sales(Filter filter) {

        List<SalesOrder> orders = salesOrderRepository.findAll().stream()
                .filter(order -> filter.includes(order.getOrderDate()))
                .filter(order -> filter.hasStatus(order.getStatus()))
                .filter(order -> filter.matches(
                        order.getId(), order.getCustomer().getName()))
                .toList();

        return new ReportTable(
                "Sales Report",
                List.of(
                        number("id", "Order No."),
                        date("date", "Order Date"),
                        text("customer", "Customer"),
                        text("status", "Status"),
                        money("total", "Total")),
                List.of(
                        count("Orders", orders.size()),
                        total("Order Value", orders.stream()
                                .filter(order -> !isCancelled(order.getStatus()))
                                .toList(), SalesOrder::getTotalAmount),
                        total("Completed Revenue", orders.stream()
                                .filter(order -> "Completed".equalsIgnoreCase(
                                        order.getStatus()))
                                .toList(), SalesOrder::getTotalAmount)),
                orders.stream()
                        .map(order -> row(
                                "id", order.getId(),
                                "date", order.getOrderDate(),
                                "customer", order.getCustomer().getName(),
                                "status", label(order.getStatus()),
                                "total", order.getTotalAmount()))
                        .toList());
    }

    private ReportTable purchases(Filter filter) {

        List<PurchaseOrder> purchases = purchaseOrderRepository.findAll()
                .stream()
                .filter(order -> filter.includes(
                        order.getCreatedAt().toLocalDate()))
                .filter(order -> filter.hasStatus(order.getStatus()))
                .filter(order -> filter.matches(
                        order.getId(), order.getSupplier().getName()))
                .toList();

        return new ReportTable(
                "Purchase Report",
                List.of(
                        number("id", "Purchase No."),
                        date("date", "Order Date"),
                        text("supplier", "Supplier"),
                        text("status", "Status"),
                        money("total", "Ordered Value"),
                        money("received", "Received Value")),
                List.of(
                        count("Purchase Orders", purchases.size()),
                        total("Ordered Value", purchases.stream()
                                .filter(order -> !isCancelled(order.getStatus()))
                                .toList(), PurchaseOrder::getTotalAmount),
                        total("Received Value",
                                purchases, AccountingService::receivedValue)),
                purchases.stream()
                        .map(order -> row(
                                "id", order.getId(),
                                "date", order.getCreatedAt().toLocalDate(),
                                "supplier", order.getSupplier().getName(),
                                "status", label(order.getStatus()),
                                "total", order.getTotalAmount(),
                                "received",
                                AccountingService.receivedValue(order)))
                        .toList());
    }

    private ReportTable expenses(Filter filter) {

        List<Expense> expenses = expenseRepository
                .findAllByOrderByExpenseDateDescIdDesc().stream()
                .filter(expense -> Boolean.TRUE.equals(expense.getActive()))
                .filter(expense -> filter.includes(expense.getExpenseDate()))
                .filter(expense -> filter.matches(
                        expense.getCategory().getName(),
                        expense.getDescription(),
                        expense.getPaymentMethod(),
                        expense.getReferenceNumber()))
                .toList();

        return new ReportTable(
                "Expense Report",
                List.of(
                        date("date", "Date"),
                        text("category", "Category"),
                        text("description", "Description"),
                        text("method", "Payment Method"),
                        text("reference", "Reference"),
                        money("amount", "Amount")),
                List.of(
                        count("Expenses", expenses.size()),
                        total("Total Amount", expenses, Expense::getAmount)),
                expenses.stream()
                        .map(expense -> row(
                                "date", expense.getExpenseDate(),
                                "category", expense.getCategory().getName(),
                                "description", expense.getDescription(),
                                "method", expense.getPaymentMethod(),
                                "reference", expense.getReferenceNumber(),
                                "amount", expense.getAmount()))
                        .toList());
    }

    private ReportTable invoices(Filter filter) {

        LocalDate today = LocalDate.now();

        List<Invoice> invoices = invoiceRepository
                .findAllByOrderByCreatedAtDesc().stream()
                .filter(invoice -> filter.includes(invoice.getInvoiceDate()))
                .filter(invoice -> "OVERDUE".equalsIgnoreCase(filter.status())
                        ? isOverdue(invoice, today)
                        : filter.hasStatus(invoiceStatus(invoice)))
                .filter(invoice -> filter.matches(
                        invoice.getInvoiceNumber(),
                        invoice.getCustomer().getName()))
                .toList();

        // Cancelled invoices are listed but are not money owed or earned
        List<Invoice> valid = invoices.stream()
                .filter(invoice -> !isCancelled(invoiceStatus(invoice)))
                .toList();

        return new ReportTable(
                "Invoice Report",
                List.of(
                        text("number", "Invoice"),
                        date("date", "Invoice Date"),
                        date("due", "Due Date"),
                        text("customer", "Customer"),
                        text("status", "Status"),
                        money("discount", "Discount"),
                        money("tax", "Tax"),
                        money("total", "Total"),
                        money("paid", "Paid"),
                        money("balance", "Balance")),
                List.of(
                        count("Invoices", invoices.size()),
                        total("Invoiced", valid, Invoice::getGrandTotal),
                        total("Paid", valid, Invoice::getPaidAmount),
                        total("Unpaid", valid, Invoice::getBalance)),
                invoices.stream()
                        .map(invoice -> row(
                                "number", invoice.getInvoiceNumber(),
                                "date", invoice.getInvoiceDate(),
                                "due", invoice.getDueDate(),
                                "customer", invoice.getCustomer().getName(),
                                "status", isOverdue(invoice, today)
                                        ? "Overdue"
                                        : label(invoiceStatus(invoice)),
                                "discount", invoice.getDiscount(),
                                "tax", invoice.getTax(),
                                "total", invoice.getGrandTotal(),
                                "paid", invoice.getPaidAmount(),
                                "balance", isCancelled(invoiceStatus(invoice))
                                        ? ZERO
                                        : invoice.getBalance()))
                        .toList());
    }

    // Older cancelled orders can still have an invoice that was left open
    private String invoiceStatus(Invoice invoice) {
        return isCancelled(invoice.getSalesOrder().getStatus())
                ? "CANCELLED"
                : invoice.getPaymentStatus();
    }

    private boolean isOverdue(Invoice invoice, LocalDate today) {
        return !isCancelled(invoiceStatus(invoice))
                && invoice.getBalance().signum() > 0
                && invoice.getDueDate().isBefore(today);
    }

    private ReportTable payroll(Filter filter) {

        List<Payroll> payrolls = payrollRepository.findByPeriod(null, null)
                .stream()
                .filter(payroll -> isInPayPeriod(payroll, filter))
                .filter(payroll -> filter.hasStatus(payroll.getStatus()))
                .filter(payroll -> filter.matches(
                        payroll.getEmployeeName(),
                        payroll.getDepartmentName()))
                .toList();

        return new ReportTable(
                "Payroll Report",
                List.of(
                        text("month", "Month"),
                        text("employee", "Employee"),
                        text("department", "Department"),
                        text("status", "Status"),
                        money("basic", "Basic Salary"),
                        money("allowances", "Allowances"),
                        money("bonuses", "Bonuses"),
                        money("deductions", "Deductions"),
                        money("net", "Net Salary"),
                        money("paid", "Paid"),
                        money("balance", "Balance")),
                List.of(
                        count("Payroll Records", payrolls.size()),
                        total("Net Salary", payrolls, Payroll::getNetSalary),
                        total("Paid", payrolls, Payroll::getPaidAmount),
                        total("Unpaid", payrolls, Payroll::getBalance)),
                payrolls.stream()
                        .map(payroll -> row(
                                "month", YearMonth.of(
                                        payroll.getPayYear(),
                                        payroll.getPayMonth()).toString(),
                                "employee", payroll.getEmployeeName(),
                                "department", payroll.getDepartmentName(),
                                "status", label(payroll.getStatus()),
                                "basic", payroll.getBasicSalary(),
                                "allowances", payroll.getAllowances(),
                                "bonuses", payroll.getBonuses(),
                                "deductions", payroll.getDeductions(),
                                "net", payroll.getNetSalary(),
                                "paid", payroll.getPaidAmount(),
                                "balance", payroll.getBalance()))
                        .toList());
    }

    // A payroll month is included when any of its days are in the range
    private boolean isInPayPeriod(Payroll payroll, Filter filter) {
        YearMonth month = YearMonth.of(
                payroll.getPayYear(), payroll.getPayMonth());

        return (filter.from() == null
                || !month.atEndOfMonth().isBefore(filter.from()))
                && (filter.to() == null
                || !month.atDay(1).isAfter(filter.to()));
    }

    private ReportTable profitAndLoss(Filter filter) {

        ProfitAndLossResponse result = accountingReportService
                .getProfitAndLoss(filter.from(), filter.to());

        List<Map<String, Object>> records = new ArrayList<>();
        records.add(line("Sales", result.sales()));
        records.add(line("Less invoice discounts", result.discounts().negate()));
        records.add(line("Net sales", result.netSales()));
        records.add(line("Less cost of goods sold",
                result.costOfGoodsSold().negate()));
        records.add(line("Gross profit", result.grossProfit()));
        records.add(line("Other income", result.otherIncome()));
        result.expenses().forEach(expense -> records.add(line(
                "Expense: " + expense.category(), expense.amount().negate())));
        records.add(line("Salaries", result.salaries().negate()));
        records.add(line("Stock losses", result.stockLosses().negate()));
        records.add(line("Net profit", result.netProfit()));

        return new ReportTable(
                "Profit and Loss Report",
                List.of(text("line", "Line"), money("amount", "Amount")),
                List.of(
                        amount("Net Sales", result.netSales()),
                        amount("Gross Profit", result.grossProfit()),
                        amount("Net Profit", result.netProfit())),
                records);
    }

    private Map<String, Object> line(String name, BigDecimal value) {
        return row("line", name, "amount", value);
    }

    private ReportTable cashFlow(Filter filter) {

        CashFlowResponse result = accountingReportService
                .getCashFlow(filter.from(), filter.to());

        List<CashFlowResponse.Entry> entries = result.entries().stream()
                .filter(entry -> filter.hasStatus(
                        entry.amount().signum() < 0 ? "OUT" : "IN"))
                .filter(entry -> filter.matches(
                        label(entry.source()), entry.description(),
                        entry.paymentMethod(), entry.referenceNumber()))
                .toList();

        BigDecimal moneyIn = sum(entries,
                entry -> entry.amount().max(ZERO));
        BigDecimal moneyOut = sum(entries,
                entry -> entry.amount().negate().max(ZERO));

        List<Summary> summary = new ArrayList<>();
        // Balances only make sense for the complete list
        if (!filter.isUsed()) {
            summary.add(amount("Opening Balance", result.openingBalance()));
        }
        summary.add(amount("Money In", moneyIn));
        summary.add(amount("Money Out", moneyOut));
        summary.add(filter.isUsed()
                ? amount("Net Change", moneyIn.subtract(moneyOut))
                : amount("Closing Balance", result.closingBalance()));

        return new ReportTable(
                "Cash Flow Report",
                List.of(
                        date("date", "Date"),
                        text("type", "Type"),
                        text("details", "Details"),
                        text("method", "Payment Method"),
                        text("reference", "Reference"),
                        money("amount", "Amount")),
                summary,
                entries.stream()
                        .map(entry -> row(
                                "date", entry.date(),
                                "type", label(entry.source()),
                                "details", entry.description(),
                                "method", entry.paymentMethod(),
                                "reference", entry.referenceNumber(),
                                "amount", entry.amount()))
                        .toList());
    }

    // Stock is valued as it is today, so the date range is not used
    private ReportTable stockValuation(Filter filter) {

        List<StockValuationResponse.Item> items = inventoryReportService
                .getValuation().items().stream()
                .filter(item -> filter.matches(
                        item.name(), item.sku(), item.category()))
                .toList();

        List<Summary> summary = new ArrayList<>();
        summary.add(count("Products", items.size()));
        summary.add(total("Value (Cost)", items,
                StockValuationResponse.Item::costValue));
        summary.add(total("Value (Selling)", items,
                StockValuationResponse.Item::retailValue));

        // Their value at cost is unknown, so the cost total is incomplete
        int withoutCost = (int) items.stream()
                .filter(item -> item.costValue() == null)
                .count();
        if (withoutCost > 0) {
            summary.add(count("Without Cost Price", withoutCost));
        }

        return new ReportTable(
                "Stock Valuation Report",
                List.of(
                        text("product", "Product"),
                        text("sku", "SKU"),
                        text("category", "Category"),
                        number("stock", "Stock"),
                        money("cost", "Average Cost"),
                        money("price", "Selling Price"),
                        money("costValue", "Value (Cost)"),
                        money("retailValue", "Value (Selling)")),
                summary,
                items.stream()
                        .map(item -> row(
                                "product", item.name(),
                                "sku", item.sku(),
                                "category", item.category(),
                                "stock", item.stockQuantity(),
                                "cost", item.averageCost(),
                                "price", item.price(),
                                "costValue", item.costValue(),
                                "retailValue", item.retailValue()))
                        .toList());
    }

    private boolean isCancelled(String status) {
        return "CANCELLED".equalsIgnoreCase(status);
    }

    // PARTIALLY_PAID becomes "Partially paid"
    private String label(String code) {
        String words = code.replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }

    // Keys and values in turn. Values may be null.
    private Map<String, Object> row(Object... pairs) {
        Map<String, Object> row = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            row.put((String) pairs[i], pairs[i + 1]);
        }
        return row;
    }

    private <T> BigDecimal sum(List<T> values, Function<T, BigDecimal> amount) {
        return values.stream()
                .map(amount)
                .filter(value -> value != null)
                .reduce(ZERO, BigDecimal::add);
    }

    private <T> Summary total(
            String name, List<T> values, Function<T, BigDecimal> amount) {
        return amount(name, sum(values, amount));
    }

    private Summary amount(String name, BigDecimal value) {
        return new Summary(name, value, "money");
    }

    private Summary count(String name, int value) {
        return new Summary(name, value, "number");
    }

    private Column text(String key, String name) {
        return new Column(key, name, "text");
    }

    private Column date(String key, String name) {
        return new Column(key, name, "date");
    }

    private Column number(String key, String name) {
        return new Column(key, name, "number");
    }

    private Column money(String key, String name) {
        return new Column(key, name, "money");
    }
}
