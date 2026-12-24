package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.AccountPaymentRequest;
import com.businesspulse.demo.entity.Invoice;
import com.businesspulse.demo.entity.InvoiceRefund;
import com.businesspulse.demo.entity.PurchaseOrder;
import com.businesspulse.demo.entity.PurchaseOrderItem;
import com.businesspulse.demo.entity.SalesOrder;
import com.businesspulse.demo.entity.Supplier;
import com.businesspulse.demo.entity.SupplierPayment;
import com.businesspulse.demo.repository.FinancialTransactionRepository;
import com.businesspulse.demo.repository.InvoiceRefundRepository;
import com.businesspulse.demo.repository.InvoiceRepository;
import com.businesspulse.demo.repository.PurchaseOrderRepository;
import com.businesspulse.demo.repository.SupplierPaymentRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountingServiceTest {

    @Mock
    private PurchaseOrderRepository purchaseOrderRepository;

    @Mock
    private SupplierPaymentRepository supplierPaymentRepository;

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private InvoiceRefundRepository refundRepository;

    @Mock
    private FinancialTransactionRepository transactionRepository;

    @Mock
    private ActivityLogService activityLogService;

    @InjectMocks
    private AccountingService accountingService;

    private AccountPaymentRequest payment(String amount) {
        return new AccountPaymentRequest(
                new BigDecimal(amount), null, " Cash ", null);
    }

    // 10 ordered at 100 each, 6 received, 200 already paid
    private void givenPurchase() {
        Supplier supplier = new Supplier();
        supplier.setName("Tech Supply");
        PurchaseOrderItem item = new PurchaseOrderItem();
        item.setQuantityOrdered(10);
        item.setQuantityReceived(6);
        item.setUnitCost(new BigDecimal("100.00"));
        PurchaseOrder order = new PurchaseOrder();
        order.setSupplier(supplier);
        order.addItem(item);
        when(purchaseOrderRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(order));
        when(supplierPaymentRepository.getTotalPaid(1L))
                .thenReturn(new BigDecimal("200.00"));
    }

    private void givenInvoice(String status, String refunded) {
        SalesOrder order = new SalesOrder();
        order.setStatus("CANCELLED".equals(status) ? "Cancelled" : "Completed");
        Invoice invoice = new Invoice();
        invoice.setSalesOrder(order);
        invoice.setPaymentStatus(status);
        invoice.setPaidAmount(new BigDecimal("500.00"));
        when(invoiceRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(invoice));
        lenient().when(refundRepository.getTotalRefunded(1L))
                .thenReturn(new BigDecimal(refunded));
    }

    private void assertConflict(Executable call) {
        assertEquals(HttpStatus.CONFLICT, assertThrows(
                ResponseStatusException.class, call).getStatusCode());
        verifyNoInteractions(activityLogService);
    }

    @Test
    void supplierCanBePaidForReceivedGoodsOnly() {
        givenPurchase();

        assertConflict(() -> accountingService.paySupplier(1L, payment("400.01")));

        accountingService.paySupplier(1L, payment("400.00"));

        ArgumentCaptor<SupplierPayment> saved =
                ArgumentCaptor.forClass(SupplierPayment.class);
        verify(supplierPaymentRepository).save(saved.capture());
        assertEquals(new BigDecimal("400.00"), saved.getValue().getAmount());
        assertEquals("Cash", saved.getValue().getPaymentMethod());
        assertEquals(LocalDate.now(), saved.getValue().getPaymentDate());
    }

    @Test
    void refundCannotExceedWhatIsLeft() {
        givenInvoice("CANCELLED", "300.00");

        assertConflict(() -> accountingService.refundInvoice(1L, payment("200.01")));

        accountingService.refundInvoice(1L, payment("200.00"));
        verify(refundRepository).save(any(InvoiceRefund.class));
    }

    @Test
    void fullyRefundedInvoiceIsRejected() {
        givenInvoice("CANCELLED", "500.00");

        assertConflict(() -> accountingService.refundInvoice(1L, payment("1.00")));
    }

    @Test
    void activeInvoiceCannotBeRefunded() {
        givenInvoice("PAID", "0.00");

        assertConflict(() -> accountingService.refundInvoice(1L, payment("1.00")));
    }
}
