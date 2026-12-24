package com.businesspulse.demo.dto;

import com.businesspulse.demo.entity.Payroll;
import com.businesspulse.demo.entity.PayrollPayment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PayrollResponse(
        Long id,
        Long employeeId,
        String employeeName,
        String departmentName,
        Integer month,
        Integer year,
        BigDecimal basicSalary,
        BigDecimal allowances,
        BigDecimal bonuses,
        BigDecimal deductions,
        BigDecimal netSalary,
        BigDecimal paidAmount,
        BigDecimal balance,
        String status,
        String notes,
        List<Payment> payments
) {

    public record Payment(
            Long id,
            BigDecimal amount,
            LocalDate paymentDate,
            String paymentMethod,
            String referenceNumber
    ) {
        static Payment from(PayrollPayment payment) {
            return new Payment(
                    payment.getId(),
                    payment.getAmount(),
                    payment.getPaymentDate(),
                    payment.getPaymentMethod(),
                    payment.getReferenceNumber());
        }
    }

    // For lists: leaves the payment history out
    public static PayrollResponse summary(Payroll payroll) {
        return from(payroll, List.of());
    }

    public static PayrollResponse detailed(Payroll payroll) {
        return from(payroll, payroll.getPayments().stream()
                .map(Payment::from)
                .toList());
    }

    private static PayrollResponse from(
            Payroll payroll, List<Payment> payments) {

        return new PayrollResponse(
                payroll.getId(),
                payroll.getEmployee().getId(),
                payroll.getEmployeeName(),
                payroll.getDepartmentName(),
                payroll.getPayMonth(),
                payroll.getPayYear(),
                payroll.getBasicSalary(),
                payroll.getAllowances(),
                payroll.getBonuses(),
                payroll.getDeductions(),
                payroll.getNetSalary(),
                payroll.getPaidAmount(),
                payroll.getBalance(),
                payroll.getStatus(),
                payroll.getNotes(),
                payments);
    }
}
