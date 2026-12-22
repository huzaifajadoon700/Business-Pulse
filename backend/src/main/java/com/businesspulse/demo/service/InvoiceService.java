
package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.InvoicePaymentRequest;
import com.businesspulse.demo.dto.InvoiceRequest;
import com.businesspulse.demo.entity.Invoice;
import com.businesspulse.demo.entity.InvoiceItem;
import com.businesspulse.demo.entity.InvoicePayment;
import com.businesspulse.demo.entity.OrderItem;
import com.businesspulse.demo.entity.SalesOrder;
import com.businesspulse.demo.repository.InvoiceRepository;
import com.businesspulse.demo.repository.SalesOrderRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final SalesOrderRepository salesOrderRepository;

    public InvoiceService(
            InvoiceRepository invoiceRepository,
            SalesOrderRepository salesOrderRepository
    ) {
        this.invoiceRepository = invoiceRepository;
        this.salesOrderRepository = salesOrderRepository;
    }

    // Create invoice from completed sales order
    @Transactional
    public Invoice createInvoice(InvoiceRequest request) {

        SalesOrder order = salesOrderRepository.findById(
                request.getSalesOrderId()
        ).orElseThrow(() ->
                new RuntimeException("Sales order not found")
        );

        if (!"Completed".equalsIgnoreCase(order.getStatus())) {
            throw new RuntimeException(
                    "Invoice can only be generated for completed orders"
            );
        }

        if (invoiceRepository.existsBySalesOrderId(order.getId())) {
            throw new RuntimeException(
                    "An invoice already exists for this sales order"
            );
        }

        if (order.getItems() == null || order.getItems().isEmpty()) {
            throw new RuntimeException(
                    "Cannot generate invoice for an order without items"
            );
        }

        LocalDate invoiceDate = request.getInvoiceDate();
        LocalDate dueDate = request.getDueDate();

        if (invoiceDate == null || dueDate == null) {
            throw new RuntimeException(
                    "Invoice date and due date are required"
            );
        }

        if (dueDate.isBefore(invoiceDate)) {
            throw new RuntimeException(
                    "Due date cannot be before invoice date"
            );
        }

        BigDecimal subtotal = order.getTotalAmount();

        BigDecimal discount = request.getDiscount() == null
                ? BigDecimal.ZERO
                : request.getDiscount();

        BigDecimal tax = request.getTax() == null
                ? BigDecimal.ZERO
                : request.getTax();

        if (discount.compareTo(BigDecimal.ZERO) < 0
                || tax.compareTo(BigDecimal.ZERO) < 0) {
            throw new RuntimeException(
                    "Discount and tax cannot be negative"
            );
        }

        if (discount.compareTo(subtotal) > 0) {
            throw new RuntimeException(
                    "Discount cannot exceed subtotal"
            );
        }

        BigDecimal grandTotal = subtotal
                .subtract(discount)
                .add(tax);

        if (grandTotal.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException(
                    "Invoice total must be greater than zero"
            );
        }

        Invoice invoice = new Invoice();

        invoice.setInvoiceNumber(generateInvoiceNumber());
        invoice.setSalesOrder(order);
        invoice.setCustomer(order.getCustomer());
        invoice.setInvoiceDate(invoiceDate);
        invoice.setDueDate(dueDate);
        invoice.setSubtotal(subtotal);
        invoice.setDiscount(discount);
        invoice.setTax(tax);
        invoice.setGrandTotal(grandTotal);
        invoice.setPaidAmount(BigDecimal.ZERO);
        invoice.setBalance(grandTotal);
        invoice.setPaymentStatus("UNPAID");
        invoice.setNotes(request.getNotes());

        // Copy sales order items into invoice snapshots
        for (OrderItem orderItem : order.getItems()) {

            InvoiceItem invoiceItem = new InvoiceItem();

            invoiceItem.setProductName(
                    orderItem.getProduct().getName()
            );

            invoiceItem.setSku(
                    orderItem.getProduct().getSku()
            );

            invoiceItem.setQuantity(orderItem.getQuantity());
            invoiceItem.setUnitPrice(orderItem.getUnitPrice());
            invoiceItem.setLineTotal(orderItem.getLineTotal());

            invoice.addItem(invoiceItem);
        }

        Invoice savedInvoice = invoiceRepository.save(invoice);

        // Initialize lazy collections before the transaction closes
        savedInvoice.getItems().size();
        savedInvoice.getPayments().size();

        return savedInvoice;
    }

    // Get all invoices
    @Transactional(readOnly = true)
    public List<Invoice> getAllInvoices() {

        List<Invoice> invoices =
                invoiceRepository.findAllByOrderByCreatedAtDesc();

        // Prevent LazyInitializationException during JSON serialization
        for (Invoice invoice : invoices) {
            invoice.getCustomer();
            invoice.getItems().size();
            invoice.getPayments().size();
        }

        return invoices;
    }

    // Get invoice by ID
    @Transactional(readOnly = true)
    public Invoice getInvoiceById(Long id) {

        return invoiceRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Invoice not found")
                );
    }

    // Get invoice with customer, items and payment history loaded
    @Transactional(readOnly = true)
    public Invoice getInvoiceWithDetails(Long id) {

        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Invoice not found")
                );

        invoice.getCustomer();
        invoice.getItems().size();
        invoice.getPayments().size();

        return invoice;
    }

    // Get IDs of sales orders that already have invoices
    @Transactional(readOnly = true)
    public List<Long> getInvoicedSalesOrderIds() {
        return invoiceRepository.findAllInvoicedSalesOrderIds();
    }

    // Add payment to invoice
    @Transactional
    public Invoice addPayment(
            Long invoiceId,
            InvoicePaymentRequest request
    ) {

        Invoice invoice = invoiceRepository.findByIdForUpdate(invoiceId)
                .orElseThrow(() ->
                        new RuntimeException("Invoice not found")
                );

        BigDecimal amount = request.getAmount();

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException(
                    "Payment amount must be greater than zero"
            );
        }

        if (amount.compareTo(invoice.getBalance()) > 0) {
            throw new RuntimeException(
                    "Payment amount cannot exceed the remaining balance"
            );
        }

        if (request.getPaymentMethod() == null
                || request.getPaymentMethod().isBlank()) {
            throw new RuntimeException(
                    "Payment method is required"
            );
        }

        InvoicePayment payment = new InvoicePayment();

        payment.setAmount(amount);

        payment.setPaymentDate(
                request.getPaymentDate() == null
                        ? LocalDate.now()
                        : request.getPaymentDate()
        );

        payment.setPaymentMethod(
                request.getPaymentMethod().trim()
        );

        payment.setReferenceNumber(request.getReferenceNumber());
        payment.setNotes(request.getNotes());

        invoice.addPayment(payment);

        BigDecimal updatedPaidAmount =
                invoice.getPaidAmount().add(amount);

        BigDecimal updatedBalance =
                invoice.getGrandTotal().subtract(updatedPaidAmount);

        invoice.setPaidAmount(updatedPaidAmount);
        invoice.setBalance(updatedBalance);

        if (updatedBalance.compareTo(BigDecimal.ZERO) == 0) {
            invoice.setPaymentStatus("PAID");
        } else if (updatedPaidAmount.compareTo(BigDecimal.ZERO) > 0) {
            invoice.setPaymentStatus("PARTIALLY_PAID");
        } else {
            invoice.setPaymentStatus("UNPAID");
        }

        Invoice savedInvoice = invoiceRepository.save(invoice);

        // Ensure payment history is available in the response
        savedInvoice.getPayments().size();
        savedInvoice.getItems().size();

        return savedInvoice;
    }

    // Generate unique invoice number
    private String generateInvoiceNumber() {

        String datePart = LocalDate.now().format(
                DateTimeFormatter.BASIC_ISO_DATE
        );

        String uniquePart = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 8)
                .toUpperCase();

        return "INV-" + datePart + "-" + uniquePart;
    }
}
