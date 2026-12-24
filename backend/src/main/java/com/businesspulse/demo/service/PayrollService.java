package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.PayrollGenerateRequest;
import com.businesspulse.demo.dto.PayrollPaymentRequest;
import com.businesspulse.demo.dto.PayrollRequest;
import com.businesspulse.demo.dto.PayrollResponse;
import com.businesspulse.demo.dto.PayrollUpdateRequest;
import com.businesspulse.demo.entity.Employee;
import com.businesspulse.demo.entity.Payroll;
import com.businesspulse.demo.entity.PayrollPayment;
import com.businesspulse.demo.exception.ResourceNotFoundException;
import com.businesspulse.demo.repository.EmployeeRepository;
import com.businesspulse.demo.repository.PayrollRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class PayrollService {

    private static final String DRAFT = "DRAFT";
    private static final String PROCESSED = "PROCESSED";
    private static final String PAID = "PAID";

    private final PayrollRepository payrollRepository;
    private final EmployeeRepository employeeRepository;
    private final ActivityLogService activityLogService;

    public PayrollService(
            PayrollRepository payrollRepository,
            EmployeeRepository employeeRepository,
            ActivityLogService activityLogService) {

        this.payrollRepository = payrollRepository;
        this.employeeRepository = employeeRepository;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public List<PayrollResponse> getPayrolls(Integer year, Integer month) {
        return payrollRepository.findByPeriod(year, month).stream()
                .map(PayrollResponse::summary)
                .toList();
    }

    @Transactional(readOnly = true)
    public PayrollResponse getPayroll(Long id) {
        return payrollRepository.findById(id)
                .map(PayrollResponse::detailed)
                .orElseThrow(() -> notFound(id));
    }

    public PayrollResponse createPayroll(PayrollRequest request) {

        Employee employee = employeeRepository.findById(request.employeeId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Employee not found with ID: " + request.employeeId()));

        YearMonth period = YearMonth.of(request.year(), request.month());

        if (joinedAfter(employee, period)) {
            throw conflict(employee.getName() + " had not joined by " + label(period));
        }

        if (exists(employee, period)) {
            throw conflict(employee.getName()
                    + " already has a payroll record for " + label(period));
        }

        Payroll payroll = newPayroll(employee, period);
        payroll.setNotes(request.notes());
        applyAmounts(
                payroll,
                request.allowances(),
                request.bonuses(),
                request.deductions());

        Payroll saved = payrollRepository.save(payroll);
        log("CREATE", saved, "Created payroll for ");

        return PayrollResponse.detailed(saved);
    }

    // Create a draft for every employee who does not have one for the month
    public Map<String, Object> generateMonthlyPayroll(
            PayrollGenerateRequest request) {

        YearMonth period = YearMonth.of(request.year(), request.month());

        int created = 0;
        int skipped = 0;

        for (Employee employee : employeeRepository.findAll()) {

            if (joinedAfter(employee, period) || exists(employee, period)) {
                skipped++;
                continue;
            }

            Payroll payroll = newPayroll(employee, period);
            applyAmounts(payroll, null, null, null);
            payrollRepository.save(payroll);
            created++;
        }

        if (created > 0) {
            activityLogService.logActivity(
                    "GENERATE",
                    "PAYROLL",
                    null,
                    "Generated " + created + " payroll drafts for " + label(period)
            );
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("created", created);
        result.put("skipped", skipped);
        return result;
    }

    public PayrollResponse updatePayroll(
            Long id, PayrollUpdateRequest request) {

        Payroll payroll = lock(id);
        requireStatus(payroll, DRAFT, "Only draft payroll can be edited");

        payroll.setNotes(request.notes());
        applyAmounts(
                payroll,
                request.allowances(),
                request.bonuses(),
                request.deductions());

        log("UPDATE", payroll, "Updated payroll for ");

        return PayrollResponse.detailed(payroll);
    }

    // Lock in the amounts so the salary can be paid
    public PayrollResponse processPayroll(Long id) {

        Payroll payroll = lock(id);
        requireStatus(payroll, DRAFT, "Only draft payroll can be processed");

        // Nothing to pay when deductions cancel out the whole salary
        payroll.setStatus(payroll.getNetSalary().signum() == 0
                ? PAID
                : PROCESSED);

        log("PROCESS", payroll, "Processed payroll for ");

        return PayrollResponse.detailed(payroll);
    }

    // Undo processing to correct a mistake, as long as nothing has been paid
    public PayrollResponse reopenPayroll(Long id) {

        Payroll payroll = lock(id);

        if (DRAFT.equals(payroll.getStatus())) {
            throw conflict("Payroll is already a draft");
        }

        if (payroll.getPaidAmount().signum() > 0) {
            throw conflict("Payroll with payments cannot be reopened");
        }

        payroll.setStatus(DRAFT);
        log("REOPEN", payroll, "Reopened payroll for ");

        return PayrollResponse.detailed(payroll);
    }

    public PayrollResponse addPayment(
            Long id, PayrollPaymentRequest request) {

        Payroll payroll = lock(id);

        if (DRAFT.equals(payroll.getStatus())) {
            throw conflict("Process the payroll before recording a payment");
        }

        if (PAID.equals(payroll.getStatus())) {
            throw conflict("This payroll is already fully paid");
        }

        if (request.amount().compareTo(payroll.getBalance()) > 0) {
            throw conflict("Payment amount cannot exceed the outstanding "
                    + payroll.getBalance().toPlainString());
        }

        PayrollPayment payment = new PayrollPayment();
        payment.setAmount(request.amount());
        payment.setPaymentDate(request.paymentDate() != null
                ? request.paymentDate()
                : LocalDate.now());
        payment.setPaymentMethod(request.paymentMethod().trim());
        payment.setReferenceNumber(request.referenceNumber());
        payroll.addPayment(payment);

        payroll.setPaidAmount(payroll.getPaidAmount().add(request.amount()));

        if (payroll.getBalance().signum() == 0) {
            payroll.setStatus(PAID);
        }

        // Flush so the new payment has its ID in the response
        payrollRepository.saveAndFlush(payroll);

        log("PAYMENT", payroll,
                "Paid " + request.amount().toPlainString() + " of payroll for ");

        return PayrollResponse.detailed(payroll);
    }

    public void deletePayroll(Long id) {

        Payroll payroll = lock(id);
        requireStatus(payroll, DRAFT, "Only draft payroll can be deleted");

        log("DELETE", payroll, "Deleted payroll for ");
        payrollRepository.delete(payroll);
    }

    private Payroll newPayroll(Employee employee, YearMonth period) {

        Payroll payroll = new Payroll();
        payroll.setEmployee(employee);
        payroll.setEmployeeName(employee.getName());
        payroll.setDepartmentName(employee.getDepartment());
        payroll.setPayYear(period.getYear());
        payroll.setPayMonth(period.getMonthValue());
        payroll.setBasicSalary(
                employee.getSalary().setScale(2, RoundingMode.HALF_UP));

        return payroll;
    }

    private void applyAmounts(
            Payroll payroll,
            BigDecimal allowances,
            BigDecimal bonuses,
            BigDecimal deductions) {

        payroll.setAllowances(zeroIfNull(allowances));
        payroll.setBonuses(zeroIfNull(bonuses));
        payroll.setDeductions(zeroIfNull(deductions));

        BigDecimal net = payroll.getBasicSalary()
                .add(payroll.getAllowances())
                .add(payroll.getBonuses())
                .subtract(payroll.getDeductions());

        if (net.signum() < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Deductions cannot exceed the total salary");
        }

        payroll.setNetSalary(net);
    }

    private BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private boolean joinedAfter(Employee employee, YearMonth period) {
        return employee.getJoiningDate() != null
                && employee.getJoiningDate().isAfter(period.atEndOfMonth());
    }

    private boolean exists(Employee employee, YearMonth period) {
        return payrollRepository.existsByEmployeeIdAndPayYearAndPayMonth(
                employee.getId(), period.getYear(), period.getMonthValue());
    }

    private Payroll lock(Long id) {
        return payrollRepository.findByIdForUpdate(id)
                .orElseThrow(() -> notFound(id));
    }

    private void requireStatus(
            Payroll payroll, String status, String message) {

        if (!status.equals(payroll.getStatus())) {
            throw conflict(message);
        }
    }

    private ResourceNotFoundException notFound(Long id) {
        return new ResourceNotFoundException("Payroll not found with ID: " + id);
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    private String label(YearMonth period) {
        return String.format(
                "%02d/%d", period.getMonthValue(), period.getYear());
    }

    private void log(String action, Payroll payroll, String text) {
        activityLogService.logActivity(
                action,
                "PAYROLL",
                payroll.getId(),
                text + payroll.getEmployeeName() + ", " + label(
                        YearMonth.of(payroll.getPayYear(), payroll.getPayMonth()))
        );
    }
}
