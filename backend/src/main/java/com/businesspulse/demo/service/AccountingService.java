package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.AccountPaymentRequest;
import com.businesspulse.demo.dto.FinancialTransactionRequest;
import com.businesspulse.demo.entity.FinancialTransaction;
import com.businesspulse.demo.entity.Invoice;
import com.businesspulse.demo.entity.InvoiceRefund;
import com.businesspulse.demo.entity.PurchaseOrder;
import com.businesspulse.demo.entity.PurchaseOrderItem;
import com.businesspulse.demo.entity.SupplierPayment;
import com.businesspulse.demo.exception.ResourceNotFoundException;
import com.businesspulse.demo.repository.FinancialTransactionRepository;
import com.businesspulse.demo.repository.InvoiceRefundRepository;
import com.businesspulse.demo.repository.InvoiceRepository;
import com.businesspulse.demo.repository.PurchaseOrderRepository;
import com.businesspulse.demo.repository.SupplierPaymentRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;

// Records money movements that the other modules do not cover.
@Service
@Transactional
public class AccountingService {

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final SupplierPaymentRepository supplierPaymentRepository;
    private final InvoiceRepository invoiceRepository;
    private final InvoiceRefundRepository refundRepository;
    private final FinancialTransactionRepository transactionRepository;
    private final ActivityLogService activityLogService;

    public AccountingService(
            PurchaseOrderRepository purchaseOrderRepository,
            SupplierPaymentRepository supplierPaymentRepository,
            InvoiceRepository invoiceRepository,
            InvoiceRefundRepository refundRepository,
            FinancialTransactionRepository transactionRepository,
            ActivityLogService activityLogService) {
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.supplierPaymentRepository = supplierPaymentRepository;
        this.invoiceRepository = invoiceRepository;
        this.refundRepository = refundRepository;
        this.transactionRepository = transactionRepository;
        this.activityLogService = activityLogService;
    }

    // Value of the goods that have arrived. Nothing is owed for the rest.
    public static BigDecimal receivedValue(PurchaseOrder order) {
        return order.getItems().stream()
                .map(AccountingService::receivedValue)
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }

    private static BigDecimal receivedValue(PurchaseOrderItem item) {
        return item.getUnitCost()
                .multiply(BigDecimal.valueOf(item.getQuantityReceived()));
    }

    public void paySupplier(Long purchaseId, AccountPaymentRequest request) {

        // The lock stops two payments from being checked against one balance
        PurchaseOrder order = purchaseOrderRepository.findByIdForUpdate(purchaseId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Purchase order not found with id: " + purchaseId));

        checkBalance(request.amount(), receivedValue(order)
                .subtract(supplierPaymentRepository.getTotalPaid(purchaseId)));

        SupplierPayment payment = new SupplierPayment();
        payment.setPurchaseOrder(order);
        payment.setAmount(request.amount());
        payment.setPaymentDate(dateOrToday(request.paymentDate()));
        payment.setPaymentMethod(request.paymentMethod().trim());
        payment.setReferenceNumber(request.referenceNumber());
        supplierPaymentRepository.save(payment);

        activityLogService.logActivity(
                "PAYMENT", "PURCHASE", purchaseId,
                "Paid " + request.amount().toPlainString()
                        + " to supplier " + order.getSupplier().getName()
                        + " for purchase order #" + purchaseId);
    }

    public void refundInvoice(Long invoiceId, AccountPaymentRequest request) {

        Invoice invoice = invoiceRepository.findByIdForUpdate(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Invoice not found"));

        if (!"CANCELLED".equals(invoice.getPaymentStatus())
                && !"Cancelled".equalsIgnoreCase(
                        invoice.getSalesOrder().getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only a cancelled invoice can be refunded");
        }

        checkBalance(request.amount(), invoice.getPaidAmount()
                .subtract(refundRepository.getTotalRefunded(invoiceId)));

        InvoiceRefund refund = new InvoiceRefund();
        refund.setInvoice(invoice);
        refund.setAmount(request.amount());
        refund.setPaymentDate(dateOrToday(request.paymentDate()));
        refund.setPaymentMethod(request.paymentMethod().trim());
        refund.setReferenceNumber(request.referenceNumber());
        refundRepository.save(refund);

        activityLogService.logActivity(
                "REFUND", "INVOICE", invoiceId,
                "Refunded " + request.amount().toPlainString()
                        + " on invoice " + invoice.getInvoiceNumber());
    }

    public FinancialTransaction addTransaction(
            FinancialTransactionRequest request) {

        FinancialTransaction transaction = new FinancialTransaction();
        transaction.setType(request.type());
        transaction.setAmount(request.amount());
        transaction.setTransactionDate(dateOrToday(request.transactionDate()));
        transaction.setPaymentMethod(request.paymentMethod().trim());
        transaction.setReferenceNumber(request.referenceNumber());
        transaction.setDescription(request.description().trim());

        FinancialTransaction saved = transactionRepository.save(transaction);

        activityLogService.logActivity(
                "CREATE", "TRANSACTION", saved.getId(),
                "Recorded " + describe(saved));

        return saved;
    }

    public void deleteTransaction(Long id) {

        FinancialTransaction transaction = transactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Transaction not found with id: " + id));

        transactionRepository.delete(transaction);

        activityLogService.logActivity(
                "DELETE", "TRANSACTION", id,
                "Deleted " + describe(transaction));
    }

    private String describe(FinancialTransaction transaction) {
        return transaction.getType() + " of "
                + transaction.getAmount().toPlainString()
                + " dated " + transaction.getTransactionDate()
                + ": " + transaction.getDescription();
    }

    private void checkBalance(BigDecimal amount, BigDecimal balance) {

        if (balance.signum() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Nothing is owed on this record");
        }

        if (amount.compareTo(balance) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Amount cannot exceed the outstanding "
                            + balance.toPlainString());
        }
    }

    private LocalDate dateOrToday(LocalDate date) {
        return date == null ? LocalDate.now() : date;
    }
}
