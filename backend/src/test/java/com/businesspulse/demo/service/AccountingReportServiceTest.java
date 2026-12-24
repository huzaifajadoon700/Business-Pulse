package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.CashFlowResponse;
import com.businesspulse.demo.dto.ProfitAndLossResponse;
import com.businesspulse.demo.dto.ReceivablesResponse;
import com.businesspulse.demo.entity.Customer;
import com.businesspulse.demo.entity.Expense;
import com.businesspulse.demo.entity.ExpenseCategory;
import com.businesspulse.demo.entity.FinancialTransaction;
import com.businesspulse.demo.entity.FinancialTransactionType;
import com.businesspulse.demo.entity.InventoryMovement;
import com.businesspulse.demo.entity.Invoice;
import com.businesspulse.demo.entity.OrderItem;
import com.businesspulse.demo.entity.Payroll;
import com.businesspulse.demo.entity.Product;
import com.businesspulse.demo.entity.SalesOrder;
import com.businesspulse.demo.repository.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountingReportServiceTest {

    private static final LocalDate FROM = LocalDate.of(2026, 12, 1);
    private static final LocalDate TO = LocalDate.of(2026, 12, 31);

    @Mock
    private SalesOrderRepository salesOrderRepository;

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private InvoicePaymentRepository invoicePaymentRepository;

    @Mock
    private InvoiceRefundRepository refundRepository;

    @Mock
    private PurchaseOrderRepository purchaseOrderRepository;

    @Mock
    private SupplierPaymentRepository supplierPaymentRepository;

    @Mock
    private ExpenseRepository expenseRepository;

    @Mock
    private PayrollRepository payrollRepository;

    @Mock
    private InventoryMovementRepository movementRepository;

    @Mock
    private FinancialTransactionRepository transactionRepository;

    @InjectMocks
    private AccountingReportService reportService;

    private BigDecimal money(String value) {
        return new BigDecimal(value);
    }

    private OrderItem item(int quantity, String savedCost, String averageCost) {
        Product product = new Product();
        product.setAverageCost(averageCost == null ? null : money(averageCost));
        OrderItem item = new OrderItem();
        item.setProduct(product);
        item.setQuantity(quantity);
        item.setUnitCost(savedCost == null ? null : money(savedCost));
        return item;
    }

    private Expense expense(String amount) {
        ExpenseCategory category = new ExpenseCategory();
        category.setName("Rent");
        Expense expense = new Expense();
        expense.setCategory(category);
        expense.setAmount(money(amount));
        expense.setExpenseDate(FROM);
        expense.setPaymentMethod("Cash");
        return expense;
    }

    private Payroll payroll(int month, String netSalary) {
        Payroll payroll = new Payroll();
        payroll.setPayYear(2026);
        payroll.setPayMonth(month);
        payroll.setNetSalary(money(netSalary));
        return payroll;
    }

    private InventoryMovement adjustment(int change, String category) {
        InventoryMovement movement = new InventoryMovement();
        movement.setMovementType(InventoryMovement.ADJUSTMENT);
        movement.setAdjustmentCategory(category);
        movement.setQuantityChange(change);
        movement.setUnitCost(money("50.0000"));
        ReflectionTestUtils.setField(
                movement, "createdAt", FROM.atTime(10, 0));
        return movement;
    }

    private FinancialTransaction transaction(
            FinancialTransactionType type, String amount, LocalDate date) {
        FinancialTransaction transaction = new FinancialTransaction();
        ReflectionTestUtils.setField(transaction, "id", 1L);
        transaction.setType(type);
        transaction.setAmount(money(amount));
        transaction.setTransactionDate(date);
        return transaction;
    }

    @Test
    void profitIncludesEveryCost() {
        SalesOrder order = new SalesOrder();
        ReflectionTestUtils.setField(order, "id", 7L);
        order.setOrderDate(FROM);
        order.setTotalAmount(money("5000.00"));
        order.addItem(item(10, "200.0000", "999.0000"));
        order.addItem(item(2, null, "100.0000"));
        order.addItem(item(1, null, null));

        when(salesOrderRepository.findCompletedBetween(FROM, TO))
                .thenReturn(List.of(order));
        when(invoiceRepository.getDiscountsByOrder())
                .thenReturn(List.<Object[]>of(new Object[]{7L, money("500.00")}));
        when(expenseRepository.findByActiveTrueAndExpenseDateBetween(FROM, TO))
                .thenReturn(List.of(expense("300.00"), expense("100.00")));
        when(payrollRepository.findProcessed()).thenReturn(List.of(
                payroll(12, "1000.00"), payroll(11, "9999.00")));
        when(movementRepository.findInPeriod(any(), any())).thenReturn(List.of(
                adjustment(-4, "DAMAGED"),
                adjustment(1, "COUNT_CORRECTION"),
                adjustment(20, "OTHER")));
        when(transactionRepository.findByTypeAndTransactionDateBetween(
                eq(FinancialTransactionType.OTHER_INCOME), any(), any()))
                .thenReturn(List.of(transaction(
                        FinancialTransactionType.OTHER_INCOME, "50.00", FROM)));

        ProfitAndLossResponse report = reportService.getProfitAndLoss(FROM, TO);

        assertEquals(money("4500.00"), report.netSales());
        // 10 x 200 saved with the sale + 2 x 100 from today's average
        assertEquals(money("2200.00"), report.costOfGoodsSold());
        assertEquals(money("2300.00"), report.grossProfit());
        assertEquals(money("51.1"), report.grossMargin());
        assertEquals(money("400.00"), report.totalExpenses());
        assertEquals(1, report.expenses().size());
        assertEquals(money("1000.00"), report.salaries());
        assertEquals(money("150.00"), report.stockLosses());
        // 2300 + 50 - 400 - 1000 - 150
        assertEquals(money("800.00"), report.netProfit());
        assertEquals(1, report.salesWithEstimatedCost());
        assertEquals(1, report.salesWithoutCost());
    }

    @Test
    void emptyPeriodHasNoMargin() {
        ProfitAndLossResponse report = reportService.getProfitAndLoss(null, null);

        assertEquals(money("0.00"), report.netProfit());
        assertNull(report.grossMargin());
    }

    @Test
    void cashFlowCarriesTheOpeningBalance() {
        when(transactionRepository.findByTransactionDateLessThanEqual(TO))
                .thenReturn(List.of(
                        transaction(FinancialTransactionType.OPENING_BALANCE,
                                "1000.00", FROM.minusDays(1)),
                        transaction(FinancialTransactionType.LOAN_RECEIVED,
                                "500.00", FROM),
                        transaction(FinancialTransactionType.OWNER_WITHDRAWAL,
                                "200.00", TO)));
        when(expenseRepository.findByActiveTrueAndExpenseDateBetween(any(), eq(TO)))
                .thenReturn(List.of());

        CashFlowResponse report = reportService.getCashFlow(FROM, TO);

        assertEquals(money("1000.00"), report.openingBalance());
        assertEquals(money("500.00"), report.moneyIn());
        assertEquals(money("200.00"), report.moneyOut());
        assertEquals(money("1300.00"), report.closingBalance());
        assertEquals(2, report.entries().size());
        assertEquals(money("-200.00"), report.entries().get(0).amount());
    }

    @Test
    void wrongDateRangeIsRejected() {
        assertThrows(ResponseStatusException.class,
                () -> reportService.getCashFlow(TO, FROM));
    }

    private Invoice invoice(int daysLate, String balance) {
        Customer customer = new Customer();
        customer.setName("Sara");
        Invoice invoice = new Invoice();
        invoice.setCustomer(customer);
        invoice.setDueDate(LocalDate.now().minusDays(daysLate));
        invoice.setBalance(money(balance));
        return invoice;
    }

    @Test
    void receivablesAreGroupedByAge() {
        when(invoiceRepository.findUnpaid()).thenReturn(List.of(
                invoice(-5, "10.00"), invoice(0, "20.00"), invoice(1, "30.00"),
                invoice(30, "40.00"), invoice(31, "50.00"), invoice(91, "60.00")));
        when(salesOrderRepository.getCompletedWithoutInvoice())
                .thenReturn(List.<Object[]>of(new Object[]{2L, money("75.00")}));

        ReceivablesResponse report = reportService.getReceivables();

        assertEquals(money("210.00"), report.total());
        assertEquals(money("180.00"), report.overdue());
        assertEquals(
                List.of(money("30.00"), money("70.00"), money("50.00"),
                        money("0.00"), money("60.00")),
                report.ageGroups().stream()
                        .map(ReceivablesResponse.AgeGroup::amount).toList());
        assertEquals(2, report.ordersWithoutInvoice());
    }
}
