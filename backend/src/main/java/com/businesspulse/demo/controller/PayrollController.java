package com.businesspulse.demo.controller;

import com.businesspulse.demo.dto.PayrollGenerateRequest;
import com.businesspulse.demo.dto.PayrollPaymentRequest;
import com.businesspulse.demo.dto.PayrollRequest;
import com.businesspulse.demo.dto.PayrollResponse;
import com.businesspulse.demo.dto.PayrollUpdateRequest;
import com.businesspulse.demo.service.PayrollService;
import com.businesspulse.demo.service.PayslipPdfService;

import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payrolls")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Payroll", description = "Admin-only APIs for monthly payroll, salary payments and payslips.")
public class PayrollController {

    private final PayrollService payrollService;
    private final PayslipPdfService payslipPdfService;

    public PayrollController(
            PayrollService payrollService,
            PayslipPdfService payslipPdfService) {
        this.payrollService = payrollService;
        this.payslipPdfService = payslipPdfService;
    }

    // Leave year and month out to get the full history
    @GetMapping
    public List<PayrollResponse> getPayrolls(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month) {
        return payrollService.getPayrolls(year, month);
    }

    @GetMapping("/{id}")
    public PayrollResponse getPayroll(@PathVariable Long id) {
        return payrollService.getPayroll(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PayrollResponse createPayroll(
            @Valid @RequestBody PayrollRequest request) {
        return payrollService.createPayroll(request);
    }

    @PostMapping("/generate")
    public Map<String, Object> generateMonthlyPayroll(
            @Valid @RequestBody PayrollGenerateRequest request) {
        return payrollService.generateMonthlyPayroll(request);
    }

    @PutMapping("/{id}")
    public PayrollResponse updatePayroll(
            @PathVariable Long id,
            @Valid @RequestBody PayrollUpdateRequest request) {
        return payrollService.updatePayroll(id, request);
    }

    @PatchMapping("/{id}/process")
    public PayrollResponse processPayroll(@PathVariable Long id) {
        return payrollService.processPayroll(id);
    }

    @PatchMapping("/{id}/reopen")
    public PayrollResponse reopenPayroll(@PathVariable Long id) {
        return payrollService.reopenPayroll(id);
    }

    @PostMapping("/{id}/payments")
    public PayrollResponse addPayment(
            @PathVariable Long id,
            @Valid @RequestBody PayrollPaymentRequest request) {
        return payrollService.addPayment(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePayroll(@PathVariable Long id) {
        payrollService.deletePayroll(id);
    }

    @GetMapping(
            value = "/{id}/payslip",
            produces = MediaType.APPLICATION_PDF_VALUE
    )
    public ResponseEntity<byte[]> downloadPayslip(@PathVariable Long id) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=payslip-" + id + ".pdf"
                )
                .body(payslipPdfService.generatePayslip(id));
    }
}
