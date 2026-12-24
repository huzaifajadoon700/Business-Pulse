package com.businesspulse.demo.controller;

import com.businesspulse.demo.dto.AccountPaymentRequest;
import com.businesspulse.demo.dto.AccountingOverviewResponse;
import com.businesspulse.demo.dto.CashFlowResponse;
import com.businesspulse.demo.dto.FinancialTransactionRequest;
import com.businesspulse.demo.dto.PayablesResponse;
import com.businesspulse.demo.dto.ProfitAndLossResponse;
import com.businesspulse.demo.dto.ReceivablesResponse;
import com.businesspulse.demo.dto.TaxSummaryResponse;
import com.businesspulse.demo.entity.FinancialTransaction;
import com.businesspulse.demo.service.AccountingReportService;
import com.businesspulse.demo.service.AccountingService;

import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/accounting")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Accounting", description = "Admin-only APIs for profit, cash flow, tax, and money owed.")
public class AccountingController {

    private final AccountingReportService reportService;
    private final AccountingService accountingService;

    public AccountingController(
            AccountingReportService reportService,
            AccountingService accountingService) {
        this.reportService = reportService;
        this.accountingService = accountingService;
    }

    @GetMapping("/overview")
    public AccountingOverviewResponse getOverview() {
        return reportService.getOverview();
    }

    @GetMapping("/profit-loss")
    public ProfitAndLossResponse getProfitAndLoss(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.getProfitAndLoss(from, to);
    }

    @GetMapping("/cash-flow")
    public CashFlowResponse getCashFlow(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.getCashFlow(from, to);
    }

    @GetMapping("/receivables")
    public ReceivablesResponse getReceivables() {
        return reportService.getReceivables();
    }

    @GetMapping("/payables")
    public PayablesResponse getPayables() {
        return reportService.getPayables();
    }

    @GetMapping("/tax")
    public TaxSummaryResponse getTaxSummary(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.getTaxSummary(from, to);
    }

    @PostMapping("/purchases/{purchaseId}/payments")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void paySupplier(
            @PathVariable Long purchaseId,
            @Valid @RequestBody AccountPaymentRequest request) {
        accountingService.paySupplier(purchaseId, request);
    }

    @PostMapping("/invoices/{invoiceId}/refunds")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void refundInvoice(
            @PathVariable Long invoiceId,
            @Valid @RequestBody AccountPaymentRequest request) {
        accountingService.refundInvoice(invoiceId, request);
    }

    @PostMapping("/transactions")
    @ResponseStatus(HttpStatus.CREATED)
    public FinancialTransaction addTransaction(
            @Valid @RequestBody FinancialTransactionRequest request) {
        return accountingService.addTransaction(request);
    }

    @DeleteMapping("/transactions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTransaction(@PathVariable Long id) {
        accountingService.deleteTransaction(id);
    }
}
