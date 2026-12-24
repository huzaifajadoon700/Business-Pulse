package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.AccountingOverviewResponse;
import com.businesspulse.demo.dto.CashFlowResponse;
import com.businesspulse.demo.dto.PayablesResponse;
import com.businesspulse.demo.dto.ProfitAndLossResponse;
import com.businesspulse.demo.dto.ReceivablesResponse;
import com.businesspulse.demo.dto.TaxSummaryResponse;
import com.businesspulse.demo.entity.Expense;
import com.businesspulse.demo.entity.FinancialTransaction;
import com.businesspulse.demo.entity.FinancialTransactionType;
import com.businesspulse.demo.entity.InventoryMovement;
import com.businesspulse.demo.entity.Invoice;
import com.businesspulse.demo.entity.OrderItem;
import com.businesspulse.demo.entity.Payroll;
import com.businesspulse.demo.entity.PurchaseOrder;
import com.businesspulse.demo.entity.SalesOrder;
import com.businesspulse.demo.repository.ExpenseRepository;
import com.businesspulse.demo.repository.FinancialTransactionRepository;
import com.businesspulse.demo.repository.InventoryMovementRepository;
import com.businesspulse.demo.repository.InvoicePaymentRepository;
import com.businesspulse.demo.repository.InvoiceRefundRepository;
import com.businesspulse.demo.repository.InvoiceRepository;
import com.businesspulse.demo.repository.PayrollRepository;
import com.businesspulse.demo.repository.PurchaseOrderRepository;
import com.businesspulse.demo.repository.SalesOrderRepository;
import com.businesspulse.demo.repository.SupplierPaymentRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@Transactional(readOnly = true)
public class AccountingReportService {

    private static final LocalDate EARLIEST = LocalDate.of(1900, 1, 1);
    private static final LocalDate LATEST = LocalDate.of(2999, 12, 31);
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);
    private static final int TREND_MONTHS = 6;

    private final SalesOrderRepository salesOrderRepository;
    private final InvoiceRepository invoiceRepository;
    private final InvoicePaymentRepository invoicePaymentRepository;
    private final InvoiceRefundRepository refundRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final SupplierPaymentRepository supplierPaymentRepository;
    private final ExpenseRepository expenseRepository;
    private final PayrollRepository payrollRepository;
    private final InventoryMovementRepository movementRepository;
    private final FinancialTransactionRepository transactionRepository;

    public AccountingReportService(
            SalesOrderRepository salesOrderRepository,
            InvoiceRepository invoiceRepository,
            InvoicePaymentRepository invoicePaymentRepository,
            InvoiceRefundRepository refundRepository,
            PurchaseOrderRepository purchaseOrderRepository,
            SupplierPaymentRepository supplierPaymentRepository,
            ExpenseRepository expenseRepository,
            PayrollRepository payrollRepository,
            InventoryMovementRepository movementRepository,
            FinancialTransactionRepository transactionRepository) {
        this.salesOrderRepository = salesOrderRepository;
        this.invoiceRepository = invoiceRepository;
        this.invoicePaymentRepository = invoicePaymentRepository;
        this.refundRepository = refundRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.supplierPaymentRepository = supplierPaymentRepository;
        this.expenseRepository = expenseRepository;
        this.payrollRepository = payrollRepository;
        this.movementRepository = movementRepository;
        this.transactionRepository = transactionRepository;
    }

    // ---------- Profit and loss ----------

    public ProfitAndLossResponse getProfitAndLoss(LocalDate from, LocalDate to) {
        checkRange(from, to);
        return calculateProfit(
                loadProfitData(startOf(from), endOf(to)), date -> true);
    }

    // Everything that changes profit in a period, loaded once so that
    // the monthly trend does not need new queries for every month.
    private record ProfitData(
            List<SalesOrder> orders,
            Map<Long, BigDecimal> discounts,
            List<Expense> expenses,
            List<Payroll> payrolls,
            List<InventoryMovement> stockLosses,
            List<FinancialTransaction> otherIncome
    ) {
    }

    private ProfitData loadProfitData(LocalDate from, LocalDate to) {
        return new ProfitData(
                salesOrderRepository.findCompletedBetween(from, to),
                toAmounts(invoiceRepository.getDiscountsByOrder()),
                expenseRepository.findByActiveTrueAndExpenseDateBetween(from, to),
                payrollRepository.findProcessed().stream()
                        .filter(payroll -> isBetween(monthOf(payroll), from, to))
                        .toList(),
                movementRepository.findInPeriod(
                                from.atStartOfDay(), to.plusDays(1).atStartOfDay())
                        .stream()
                        .filter(this::isStockLoss)
                        .toList(),
                transactionRepository.findByTypeAndTransactionDateBetween(
                        FinancialTransactionType.OTHER_INCOME, from, to));
    }

    private ProfitAndLossResponse calculateProfit(
            ProfitData data, Predicate<LocalDate> inPeriod) {

        List<SalesOrder> orders = data.orders().stream()
                .filter(order -> inPeriod.test(order.getOrderDate()))
                .toList();

        BigDecimal sales = sum(orders, SalesOrder::getTotalAmount);
        BigDecimal discounts = sum(orders, order ->
                data.discounts().getOrDefault(order.getId(), ZERO));
        // Sales tax is not income, so it is never part of sales
        BigDecimal netSales = sales.subtract(discounts);

        List<OrderItem> items = orders.stream()
                .flatMap(order -> order.getItems().stream())
                .toList();
        BigDecimal costOfGoodsSold = sum(items, this::costOf);
        BigDecimal grossProfit = netSales.subtract(costOfGoodsSold);

        List<ProfitAndLossResponse.ExpenseLine> expenses = data.expenses()
                .stream()
                .filter(expense -> inPeriod.test(expense.getExpenseDate()))
                .collect(Collectors.groupingBy(
                        expense -> expense.getCategory().getName(),
                        Collectors.reducing(
                                ZERO, Expense::getAmount, BigDecimal::add)))
                .entrySet().stream()
                .map(entry -> new ProfitAndLossResponse.ExpenseLine(
                        entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing(
                        ProfitAndLossResponse.ExpenseLine::amount).reversed())
                .toList();

        BigDecimal totalExpenses = sum(
                expenses, ProfitAndLossResponse.ExpenseLine::amount);
        // Counted when the work was done, even if not paid yet
        BigDecimal salaries = sum(data.payrolls().stream()
                .filter(payroll -> inPeriod.test(monthOf(payroll)))
                .toList(), Payroll::getNetSalary);
        BigDecimal stockLosses = sum(data.stockLosses().stream()
                .filter(movement -> inPeriod.test(
                        movement.getCreatedAt().toLocalDate()))
                .toList(), this::lossOf);
        BigDecimal otherIncome = sum(data.otherIncome().stream()
                .filter(income -> inPeriod.test(income.getTransactionDate()))
                .toList(), FinancialTransaction::getAmount);

        return new ProfitAndLossResponse(
                sales,
                discounts,
                netSales,
                costOfGoodsSold,
                grossProfit,
                netSales.signum() == 0 ? null : grossProfit
                        .multiply(BigDecimal.valueOf(100))
                        .divide(netSales, 1, RoundingMode.HALF_UP),
                otherIncome,
                expenses,
                totalExpenses,
                salaries,
                stockLosses,
                grossProfit.add(otherIncome)
                        .subtract(totalExpenses)
                        .subtract(salaries)
                        .subtract(stockLosses),
                (int) items.stream()
                        .filter(item -> item.getUnitCost() == null
                                && item.getProduct().getAverageCost() != null)
                        .count(),
                (int) items.stream()
                        .filter(item -> item.getUnitCost() == null
                                && item.getProduct().getAverageCost() == null)
                        .count());
    }

    private BigDecimal costOf(OrderItem item) {

        BigDecimal unitCost = item.getUnitCost() != null
                ? item.getUnitCost()
                : item.getProduct().getAverageCost();

        BigDecimal cost = InventoryCosting.value(unitCost, item.getQuantity());

        return cost == null ? ZERO : cost;
    }

    // Removed stock is a loss. Stock added after a count cancels an earlier
    // loss, but other added stock is not treated as income.
    private boolean isStockLoss(InventoryMovement movement) {
        return InventoryMovement.ADJUSTMENT.equals(movement.getMovementType())
                && movement.getUnitCost() != null
                && (movement.getQuantityChange() < 0
                || "COUNT_CORRECTION".equals(movement.getAdjustmentCategory()));
    }

    private BigDecimal lossOf(InventoryMovement movement) {
        return InventoryCosting.value(
                movement.getUnitCost(), -movement.getQuantityChange());
    }

    // A month's salary belongs to that month, dated on its first day
    private LocalDate monthOf(Payroll payroll) {
        return LocalDate.of(payroll.getPayYear(), payroll.getPayMonth(), 1);
    }

    // ---------- Cash flow ----------

    public CashFlowResponse getCashFlow(LocalDate from, LocalDate to) {

        checkRange(from, to);

        LocalDate start = startOf(from);
        List<CashFlowResponse.Entry> all = findMoneyEntries(endOf(to));

        BigDecimal opening = sum(all.stream()
                .filter(entry -> entry.date().isBefore(start))
                .toList(), CashFlowResponse.Entry::amount);

        List<CashFlowResponse.Entry> entries = all.stream()
                .filter(entry -> !entry.date().isBefore(start))
                .sorted(Comparator.comparing(CashFlowResponse.Entry::date)
                        .thenComparing(CashFlowResponse.Entry::id)
                        .reversed())
                .toList();

        List<CashFlowResponse.SourceTotal> sources = entries.stream()
                .collect(Collectors.groupingBy(
                        CashFlowResponse.Entry::source,
                        TreeMap::new,
                        Collectors.toList()))
                .entrySet().stream()
                .map(entry -> new CashFlowResponse.SourceTotal(
                        entry.getKey(),
                        moneyIn(entry.getValue()),
                        moneyOut(entry.getValue())))
                .toList();

        BigDecimal moneyIn = moneyIn(entries);
        BigDecimal moneyOut = moneyOut(entries);
        BigDecimal netChange = moneyIn.subtract(moneyOut);

        return new CashFlowResponse(
                opening, moneyIn, moneyOut, netChange,
                opening.add(netChange), sources, entries);
    }

    // Real money that came in or went out, from every module.
    private List<CashFlowResponse.Entry> findMoneyEntries(LocalDate to) {

        return Stream.of(
                invoicePaymentRepository.findUntil(to).stream()
                        .map(payment -> new CashFlowResponse.Entry(
                                "CUSTOMER_PAYMENT", payment.getId(),
                                payment.getPaymentDate(),
                                payment.getInvoice().getInvoiceNumber() + " - "
                                        + payment.getInvoice().getCustomer().getName(),
                                payment.getPaymentMethod(),
                                payment.getReferenceNumber(),
                                payment.getAmount())),
                refundRepository.findUntil(to).stream()
                        .map(refund -> new CashFlowResponse.Entry(
                                "CUSTOMER_REFUND", refund.getId(),
                                refund.getPaymentDate(),
                                refund.getInvoice().getInvoiceNumber() + " - "
                                        + refund.getInvoice().getCustomer().getName(),
                                refund.getPaymentMethod(),
                                refund.getReferenceNumber(),
                                refund.getAmount().negate())),
                supplierPaymentRepository.findUntil(to).stream()
                        .map(payment -> new CashFlowResponse.Entry(
                                "SUPPLIER_PAYMENT", payment.getId(),
                                payment.getPaymentDate(),
                                "Purchase #" + payment.getPurchaseOrder().getId()
                                        + " - " + payment.getPurchaseOrder()
                                                .getSupplier().getName(),
                                payment.getPaymentMethod(),
                                payment.getReferenceNumber(),
                                payment.getAmount().negate())),
                expenseRepository.findByActiveTrueAndExpenseDateBetween(EARLIEST, to)
                        .stream()
                        .map(expense -> new CashFlowResponse.Entry(
                                "EXPENSE", expense.getId(),
                                expense.getExpenseDate(),
                                expense.getCategory().getName()
                                        + (expense.getDescription() == null
                                        || expense.getDescription().isBlank()
                                        ? ""
                                        : " - " + expense.getDescription()),
                                expense.getPaymentMethod(),
                                expense.getReferenceNumber(),
                                expense.getAmount().negate())),
                payrollRepository.findPaymentsUntil(to).stream()
                        .map(payment -> new CashFlowResponse.Entry(
                                "SALARY", payment.getId(),
                                payment.getPaymentDate(),
                                "Salary - " + payment.getPayroll().getEmployeeName(),
                                payment.getPaymentMethod(),
                                payment.getReferenceNumber(),
                                payment.getAmount().negate())),
                transactionRepository.findByTransactionDateLessThanEqual(to).stream()
                        .map(transaction -> new CashFlowResponse.Entry(
                                transaction.getType().name(), transaction.getId(),
                                transaction.getTransactionDate(),
                                transaction.getDescription(),
                                transaction.getPaymentMethod(),
                                transaction.getReferenceNumber(),
                                transaction.getType().isMoneyIn()
                                        ? transaction.getAmount()
                                        : transaction.getAmount().negate()))
        ).flatMap(Function.identity()).toList();
    }

    private BigDecimal moneyIn(List<CashFlowResponse.Entry> entries) {
        return sum(entries, entry -> entry.amount().max(ZERO));
    }

    private BigDecimal moneyOut(List<CashFlowResponse.Entry> entries) {
        return sum(entries, entry -> entry.amount().negate().max(ZERO));
    }

    // ---------- Receivables and payables ----------

    public ReceivablesResponse getReceivables() {

        LocalDate today = LocalDate.now();

        List<ReceivablesResponse.OpenInvoice> invoices =
                invoiceRepository.findUnpaid().stream()
                        .map(invoice -> new ReceivablesResponse.OpenInvoice(
                                invoice.getId(),
                                invoice.getInvoiceNumber(),
                                invoice.getCustomer().getName(),
                                invoice.getInvoiceDate(),
                                invoice.getDueDate(),
                                Math.max(0, ChronoUnit.DAYS.between(
                                        invoice.getDueDate(), today)),
                                invoice.getGrandTotal(),
                                invoice.getPaidAmount(),
                                invoice.getBalance()))
                        .toList();

        Object[] withoutInvoice =
                salesOrderRepository.getCompletedWithoutInvoice().get(0);

        return new ReceivablesResponse(
                sum(invoices, ReceivablesResponse.OpenInvoice::balance),
                sum(invoices.stream()
                                .filter(invoice -> invoice.daysOverdue() > 0)
                                .toList(),
                        ReceivablesResponse.OpenInvoice::balance),
                List.of(
                        ageGroup("Not due yet", invoices, 0, 0),
                        ageGroup("1-30 days late", invoices, 1, 30),
                        ageGroup("31-60 days late", invoices, 31, 60),
                        ageGroup("61-90 days late", invoices, 61, 90),
                        ageGroup("Over 90 days late", invoices, 91, Long.MAX_VALUE)),
                invoices,
                ((Number) withoutInvoice[0]).longValue(),
                (BigDecimal) withoutInvoice[1]);
    }

    private ReceivablesResponse.AgeGroup ageGroup(
            String label, List<ReceivablesResponse.OpenInvoice> invoices,
            long minDays, long maxDays) {

        List<ReceivablesResponse.OpenInvoice> group = invoices.stream()
                .filter(invoice -> invoice.daysOverdue() >= minDays
                        && invoice.daysOverdue() <= maxDays)
                .toList();

        return new ReceivablesResponse.AgeGroup(
                label, group.size(),
                sum(group, ReceivablesResponse.OpenInvoice::balance));
    }

    public PayablesResponse getPayables() {

        Map<Long, BigDecimal> paid =
                toAmounts(supplierPaymentRepository.getTotalsByPurchase());
        Map<Long, BigDecimal> refunded =
                toAmounts(refundRepository.getTotalsByInvoice());

        List<PayablesResponse.PurchaseBill> purchases =
                purchaseOrderRepository.findAll().stream()
                        .map(order -> toBill(
                                order, paid.getOrDefault(order.getId(), ZERO)))
                        .filter(bill -> bill.balance().signum() > 0)
                        .sorted(Comparator.comparing(
                                PayablesResponse.PurchaseBill::orderDate)
                                .thenComparing(
                                        PayablesResponse.PurchaseBill::purchaseId))
                        .toList();

        List<PayablesResponse.RefundDue> refundsDue =
                invoiceRepository.findCancelledWithPayments().stream()
                        .map(invoice -> toRefundDue(
                                invoice, refunded.getOrDefault(invoice.getId(), ZERO)))
                        .filter(refund -> refund.balance().signum() > 0)
                        .toList();

        BigDecimal suppliers = sum(
                purchases, PayablesResponse.PurchaseBill::balance);
        BigDecimal salaries = sum(
                payrollRepository.findProcessed(), Payroll::getBalance);
        BigDecimal refunds = sum(
                refundsDue, PayablesResponse.RefundDue::balance);
        BigDecimal salesTax = getTaxOwed().max(ZERO);

        return new PayablesResponse(
                suppliers.add(salaries).add(refunds).add(salesTax),
                suppliers, salaries, refunds, salesTax, purchases, refundsDue);
    }

    private PayablesResponse.PurchaseBill toBill(
            PurchaseOrder order, BigDecimal paid) {

        BigDecimal received = AccountingService.receivedValue(order);

        return new PayablesResponse.PurchaseBill(
                order.getId(),
                order.getSupplier().getName(),
                order.getCreatedAt().toLocalDate(),
                order.getStatus(),
                received,
                paid,
                received.subtract(paid));
    }

    private PayablesResponse.RefundDue toRefundDue(
            Invoice invoice, BigDecimal refunded) {
        return new PayablesResponse.RefundDue(
                invoice.getId(),
                invoice.getInvoiceNumber(),
                invoice.getCustomer().getName(),
                invoice.getPaidAmount(),
                refunded,
                invoice.getPaidAmount().subtract(refunded));
    }

    // ---------- Sales tax ----------

    public TaxSummaryResponse getTaxSummary(LocalDate from, LocalDate to) {

        checkRange(from, to);

        List<Invoice> invoices = invoiceRepository.findValidUntil(endOf(to))
                .stream()
                .filter(invoice -> !invoice.getInvoiceDate().isBefore(startOf(from)))
                .toList();

        List<TaxSummaryResponse.MonthlyTax> months = invoices.stream()
                .collect(Collectors.groupingBy(
                        invoice -> YearMonth.from(invoice.getInvoiceDate()),
                        TreeMap::new,
                        Collectors.toList()))
                .entrySet().stream()
                .map(entry -> new TaxSummaryResponse.MonthlyTax(
                        entry.getKey().toString(),
                        entry.getValue().size(),
                        sum(entry.getValue(), this::taxableAmount),
                        sum(entry.getValue(), Invoice::getTax)))
                .toList();

        return new TaxSummaryResponse(
                sum(invoices, this::taxableAmount),
                sum(invoices, Invoice::getTax),
                getTaxPaid(startOf(from), endOf(to)),
                getTaxOwed(),
                months);
    }

    private BigDecimal taxableAmount(Invoice invoice) {
        return invoice.getTax().signum() == 0
                ? ZERO
                : invoice.getSubtotal().subtract(invoice.getDiscount());
    }

    private BigDecimal getTaxPaid(LocalDate from, LocalDate to) {
        return sum(transactionRepository.findByTypeAndTransactionDateBetween(
                        FinancialTransactionType.TAX_PAYMENT, from, to),
                FinancialTransaction::getAmount);
    }

    private BigDecimal getTaxOwed() {
        LocalDate today = LocalDate.now();
        return sum(invoiceRepository.findValidUntil(today), Invoice::getTax)
                .subtract(getTaxPaid(EARLIEST, today));
    }

    // ---------- Overview ----------

    public AccountingOverviewResponse getOverview() {

        LocalDate today = LocalDate.now();
        YearMonth current = YearMonth.from(today);
        YearMonth first = current.minusMonths(TREND_MONTHS - 1L);

        ProfitData data = loadProfitData(
                first.atDay(1), current.atEndOfMonth());

        List<AccountingOverviewResponse.MonthlyResult> months = new ArrayList<>();

        for (YearMonth month = first;
             !month.isAfter(current);
             month = month.plusMonths(1)) {

            YearMonth selected = month;
            ProfitAndLossResponse result = calculateProfit(
                    data, date -> YearMonth.from(date).equals(selected));

            months.add(new AccountingOverviewResponse.MonthlyResult(
                    month.toString(),
                    result.netSales(),
                    result.costOfGoodsSold()
                            .add(result.totalExpenses())
                            .add(result.salaries())
                            .add(result.stockLosses()),
                    result.netProfit()));
        }

        ReceivablesResponse receivables = getReceivables();

        return new AccountingOverviewResponse(
                months.get(TREND_MONTHS - 1).netProfit(),
                months.get(TREND_MONTHS - 2).netProfit(),
                sum(findMoneyEntries(today), CashFlowResponse.Entry::amount),
                receivables.total(),
                receivables.overdue(),
                getPayables().total(),
                months);
    }

    // ---------- Helpers ----------

    private void checkRange(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "From date cannot be after to date");
        }
    }

    private LocalDate startOf(LocalDate from) {
        return from == null ? EARLIEST : from;
    }

    private LocalDate endOf(LocalDate to) {
        return to == null ? LATEST : to;
    }

    private boolean isBetween(LocalDate date, LocalDate from, LocalDate to) {
        return !date.isBefore(from) && !date.isAfter(to);
    }

    // Rows of [ID, amount]
    private Map<Long, BigDecimal> toAmounts(List<Object[]> rows) {
        return rows.stream().collect(Collectors.toMap(
                row -> (Long) row[0],
                row -> (BigDecimal) row[1]));
    }

    private <T> BigDecimal sum(List<T> values, Function<T, BigDecimal> amount) {
        return values.stream().map(amount).reduce(ZERO, BigDecimal::add);
    }
}
