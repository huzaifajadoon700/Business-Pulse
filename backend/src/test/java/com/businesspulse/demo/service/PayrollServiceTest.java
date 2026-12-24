package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.PayrollGenerateRequest;
import com.businesspulse.demo.dto.PayrollPaymentRequest;
import com.businesspulse.demo.dto.PayrollRequest;
import com.businesspulse.demo.dto.PayrollResponse;
import com.businesspulse.demo.dto.PayrollUpdateRequest;
import com.businesspulse.demo.entity.Employee;
import com.businesspulse.demo.entity.Payroll;
import com.businesspulse.demo.repository.EmployeeRepository;
import com.businesspulse.demo.repository.PayrollRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PayrollServiceTest {

    @Mock
    private PayrollRepository payrollRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private ActivityLogService activityLogService;

    @InjectMocks
    private PayrollService payrollService;

    private Employee employee;

    @BeforeEach
    void setUp() {
        employee = employee(1L, LocalDate.of(2026, 11, 15));
    }

    private Employee employee(Long id, LocalDate joiningDate) {
        Employee result = new Employee();
        result.setId(id);
        result.setName("Ali Khan");
        result.setDepartment("Engineering");
        result.setSalary(new BigDecimal("50000.00"));
        result.setJoiningDate(joiningDate);
        return result;
    }

    private BigDecimal money(String value) {
        return new BigDecimal(value);
    }

    private PayrollRequest request(int month, String deductions) {
        return new PayrollRequest(1L, month, 2026,
                money("5000.00"), money("2000.50"), money(deductions), null);
    }

    private Payroll givenPayroll(String status, String paid) {
        Payroll payroll = new Payroll();
        payroll.setEmployee(employee);
        payroll.setEmployeeName("Ali Khan");
        payroll.setDepartmentName("Engineering");
        payroll.setPayYear(2026);
        payroll.setPayMonth(12);
        payroll.setBasicSalary(money("50000.00"));
        payroll.setNetSalary(money("50000.00"));
        payroll.setPaidAmount(money(paid));
        payroll.setStatus(status);
        when(payrollRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(payroll));
        return payroll;
    }

    private PayrollPaymentRequest payment(String amount) {
        return new PayrollPaymentRequest(money(amount), null, "Cash", null);
    }

    private void assertRejected(HttpStatus status, Runnable action) {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, action::run);
        assertEquals(status, exception.getStatusCode());
    }

    @Test
    void createPayroll_shouldCalculateNetAndKeepSalarySnapshot() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        Payroll[] stored = new Payroll[1];
        when(payrollRepository.save(any())).thenAnswer(invocation ->
                stored[0] = invocation.getArgument(0));

        PayrollResponse result =
                payrollService.createPayroll(request(12, "1000.25"));

        assertEquals(money("56000.25"), result.netSalary());
        assertEquals("DRAFT", result.status());

        employee.setSalary(money("90000.00"));
        assertEquals(money("50000.00"), stored[0].getBasicSalary());
    }

    @Test
    void createPayroll_shouldRejectDuplicatePeriod() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(payrollRepository.existsByEmployeeIdAndPayYearAndPayMonth(1L, 2026, 12))
                .thenReturn(true);

        assertRejected(HttpStatus.CONFLICT,
                () -> payrollService.createPayroll(request(12, "0")));
        verify(payrollRepository, never()).save(any());
    }

    @Test
    void createPayroll_shouldRejectMonthBeforeJoining() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        assertRejected(HttpStatus.CONFLICT,
                () -> payrollService.createPayroll(request(10, "0")));
    }

    @Test
    void createPayroll_shouldRejectDeductionsAboveSalary() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        assertRejected(HttpStatus.BAD_REQUEST,
                () -> payrollService.createPayroll(request(12, "57000.51")));
        verify(payrollRepository, never()).save(any());
    }

    @Test
    void generate_shouldSkipExistingAndNotYetJoinedEmployees() {
        when(employeeRepository.findAll()).thenReturn(List.of(
                employee,
                employee(2L, LocalDate.of(2026, 1, 1)),
                employee(3L, LocalDate.of(2027, 1, 1))));
        when(payrollRepository.existsByEmployeeIdAndPayYearAndPayMonth(1L, 2026, 12))
                .thenReturn(false);
        when(payrollRepository.existsByEmployeeIdAndPayYearAndPayMonth(2L, 2026, 12))
                .thenReturn(true);

        Map<String, Object> result = payrollService.generateMonthlyPayroll(
                new PayrollGenerateRequest(12, 2026));

        assertEquals(1, result.get("created"));
        assertEquals(2, result.get("skipped"));
        verify(payrollRepository, times(1)).save(any());
    }

    @Test
    void payments_shouldMoveFromPartialToPaid() {
        givenPayroll("PROCESSED", "0.00");

        PayrollResponse partial =
                payrollService.addPayment(1L, payment("20000.00"));
        assertEquals("PROCESSED", partial.status());
        assertEquals(money("30000.00"), partial.balance());

        PayrollResponse full =
                payrollService.addPayment(1L, payment("30000.00"));
        assertEquals("PAID", full.status());
        assertEquals(2, full.payments().size());
    }

    @Test
    void addPayment_shouldRejectMoreThanOutstanding() {
        Payroll payroll = givenPayroll("PROCESSED", "20000.00");

        assertRejected(HttpStatus.CONFLICT,
                () -> payrollService.addPayment(1L, payment("30000.01")));
        assertEquals(money("20000.00"), payroll.getPaidAmount());
    }

    @Test
    void addPayment_shouldRejectDraft() {
        givenPayroll("DRAFT", "0.00");

        assertRejected(HttpStatus.CONFLICT,
                () -> payrollService.addPayment(1L, payment("1.00")));
    }

    @Test
    void processedPayroll_shouldNotBeEditedOrDeleted() {
        givenPayroll("PROCESSED", "0.00");

        assertRejected(HttpStatus.CONFLICT, () -> payrollService.updatePayroll(
                1L, new PayrollUpdateRequest(null, null, null, null)));
        assertRejected(HttpStatus.CONFLICT,
                () -> payrollService.deletePayroll(1L));
        verify(payrollRepository, never()).delete(any());
    }

    @Test
    void reopen_shouldOnlyWorkBeforeAnyPayment() {
        Payroll payroll = givenPayroll("PROCESSED", "0.00");
        payrollService.reopenPayroll(1L);
        assertEquals("DRAFT", payroll.getStatus());

        givenPayroll("PROCESSED", "100.00");
        assertRejected(HttpStatus.CONFLICT,
                () -> payrollService.reopenPayroll(1L));
    }
}
