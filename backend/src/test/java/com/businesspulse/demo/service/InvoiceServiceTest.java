package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.InvoicePaymentRequest;
import com.businesspulse.demo.dto.InvoiceRequest;
import com.businesspulse.demo.entity.Invoice;
import com.businesspulse.demo.entity.SalesOrder;
import com.businesspulse.demo.exception.ResourceNotFoundException;
import com.businesspulse.demo.repository.InvoiceRepository;
import com.businesspulse.demo.repository.SalesOrderRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InvoiceServiceTest {

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private SalesOrderRepository salesOrderRepository;

    @Mock
    private ActivityLogService activityLogService;

    @InjectMocks
    private InvoiceService invoiceService;

    private Invoice givenInvoice(String orderStatus, String paymentStatus) {
        SalesOrder order = new SalesOrder();
        order.setStatus(orderStatus);

        Invoice invoice = new Invoice();
        invoice.setSalesOrder(order);
        invoice.setGrandTotal(new BigDecimal("1000.00"));
        invoice.setPaidAmount(BigDecimal.ZERO);
        invoice.setBalance(new BigDecimal("1000.00"));
        invoice.setPaymentStatus(paymentStatus);

        when(invoiceRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(invoice));
        return invoice;
    }

    private InvoicePaymentRequest payment(String amount) {
        InvoicePaymentRequest request = new InvoicePaymentRequest();
        request.setAmount(new BigDecimal(amount));
        request.setPaymentMethod("Cash");
        return request;
    }

    private void assertPaymentRejected(
            HttpStatus status, String message, String amount) {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> invoiceService.addPayment(1L, payment(amount))
        );

        assertEquals(status, exception.getStatusCode());
        assertEquals(message, exception.getReason());
        verify(invoiceRepository, never()).save(any());
    }

    @Test
    void addPayment_shouldUpdateBalance() {
        Invoice invoice = givenInvoice("Completed", "UNPAID");
        when(invoiceRepository.save(invoice)).thenReturn(invoice);

        invoiceService.addPayment(1L, payment("400.00"));

        assertEquals(new BigDecimal("600.00"), invoice.getBalance());
        assertEquals("PARTIALLY_PAID", invoice.getPaymentStatus());
    }

    @Test
    void addPayment_shouldExplainOverpayment() {
        givenInvoice("Completed", "UNPAID");

        assertPaymentRejected(
                HttpStatus.CONFLICT,
                "Payment amount cannot exceed the remaining balance",
                "1000.01");
    }

    @Test
    void addPayment_shouldRejectCancelledInvoice() {
        givenInvoice("Cancelled", "CANCELLED");

        assertPaymentRejected(
                HttpStatus.CONFLICT,
                "Cannot record a payment because the sales order was cancelled",
                "100.00");
    }

    @Test
    void addPayment_shouldRejectOpenInvoiceOfCancelledOrder() {
        givenInvoice("Cancelled", "UNPAID");

        assertPaymentRejected(
                HttpStatus.CONFLICT,
                "Cannot record a payment because the sales order was cancelled",
                "100.00");
    }

    @Test
    void createInvoice_shouldExplainOrderIsNotCompleted() {
        SalesOrder order = new SalesOrder();
        order.setStatus("Pending");
        when(salesOrderRepository.findById(1L))
                .thenReturn(Optional.of(order));

        InvoiceRequest request = new InvoiceRequest();
        request.setSalesOrderId(1L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> invoiceService.createInvoice(request)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals(
                "Invoice can only be generated for completed orders",
                exception.getReason());
    }

    @Test
    void getInvoice_shouldReportMissingInvoice() {
        when(invoiceRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> invoiceService.getInvoiceWithDetails(99L)
        );
    }
}
