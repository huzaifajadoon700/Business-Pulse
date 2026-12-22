
package com.businesspulse.demo.controller;

import com.businesspulse.demo.dto.InvoicePaymentRequest;
import com.businesspulse.demo.dto.InvoiceRequest;
import com.businesspulse.demo.entity.Invoice;
import com.businesspulse.demo.service.InvoicePdfService;
import com.businesspulse.demo.service.InvoiceService;

import jakarta.validation.Valid;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/invoices")
@CrossOrigin(origins = "http://localhost:5173")
public class InvoiceController {

    private final InvoiceService invoiceService;
    private final InvoicePdfService invoicePdfService;

    public InvoiceController(
            InvoiceService invoiceService,
            InvoicePdfService invoicePdfService
    ) {
        this.invoiceService = invoiceService;
        this.invoicePdfService = invoicePdfService;
    }

    // Get all invoices
    @GetMapping
    public ResponseEntity<List<Invoice>> getAllInvoices() {
        return ResponseEntity.ok(
                invoiceService.getAllInvoices()
        );
    }

    // Get IDs of sales orders that already have invoices
    @GetMapping("/invoiced-order-ids")
    public ResponseEntity<List<Long>> getInvoicedSalesOrderIds() {
        return ResponseEntity.ok(
                invoiceService.getInvoicedSalesOrderIds()
        );
    }

    // Get invoice by ID
    @GetMapping("/{id}")
    public ResponseEntity<Invoice> getInvoiceById(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                invoiceService.getInvoiceWithDetails(id)
        );
    }

    // Create invoice from completed sales order
    @PostMapping
    public ResponseEntity<Invoice> createInvoice(
            @Valid @RequestBody InvoiceRequest request
    ) {
        Invoice invoice = invoiceService.createInvoice(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(invoice);
    }

    // Record payment against invoice
    @PostMapping("/{invoiceId}/payments")
    public ResponseEntity<Invoice> addPayment(
            @PathVariable Long invoiceId,
            @Valid @RequestBody InvoicePaymentRequest request
    ) {
        return ResponseEntity.ok(
                invoiceService.addPayment(invoiceId, request)
        );
    }

    // Download invoice PDF
    @GetMapping(
            value = "/{id}/pdf",
            produces = MediaType.APPLICATION_PDF_VALUE
    )
    public ResponseEntity<byte[]> downloadInvoicePdf(
            @PathVariable Long id
    ) {
        byte[] pdf = invoicePdfService.generateInvoicePdf(id);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=invoice-" + id + ".pdf"
                )
                .body(pdf);
    }
}
