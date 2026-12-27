
package com.businesspulse.demo.service;

import com.businesspulse.demo.entity.Department;
import com.businesspulse.demo.entity.Employee;
import com.businesspulse.demo.exception.ResourceNotFoundException;
import com.businesspulse.demo.repository.DepartmentRepository;
import com.businesspulse.demo.repository.PayrollRepository;
import com.businesspulse.demo.repository.EmployeeRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.InOrder;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private ActivityLogService activityLogService;

    @Mock
    private PayrollRepository payrollRepository;

    @InjectMocks
    private EmployeeService employeeService;

    private Employee employee;
    private Department department;

    @BeforeEach
    void setUp() {

        department = new Department();
        department.setId(1L);
        department.setName("Engineering");
        department.setDescription("Engineering Department");

        employee = new Employee();
        employee.setId(1L);
        employee.setName("Ali Khan");
        employee.setEmail("ali@example.com");
        employee.setDepartment("Engineering");
        employee.setSalary(new BigDecimal("80000.00"));
        employee.setJoiningDate(LocalDate.of(2025, 1, 15));
    }

    @AfterEach
    void cleanUp() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getAllEmployeesShouldReturnAllEmployees() {

        when(employeeRepository.findAll())
                .thenReturn(List.of(employee));

        List<Employee> result = employeeService.getAllEmployees();

        assertEquals(1, result.size());
        assertEquals("Ali Khan", result.get(0).getName());

        verify(employeeRepository).findAll();
    }

    @Test
    void getEmployeeByIdShouldReturnEmployee() {

        when(employeeRepository.findById(1L))
                .thenReturn(Optional.of(employee));

        Employee result = employeeService.getEmployeeById(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("Ali Khan", result.getName());

        verify(employeeRepository).findById(1L);
    }

    @Test
    void getEmployeeByIdShouldThrowExceptionWhenNotFound() {

        when(employeeRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> employeeService.getEmployeeById(99L)
        );

        verify(employeeRepository).findById(99L);
    }

    @Test
    void createEmployeeShouldSaveEmployeeAndLogActivity() {

        when(departmentRepository.findByNameIgnoreCase("Engineering"))
                .thenReturn(Optional.of(department));

        when(employeeRepository.save(employee))
                .thenReturn(employee);

        Employee result = employeeService.createEmployee(employee);

        assertNotNull(result);
        assertEquals("Ali Khan", result.getName());
        assertEquals(department, result.getDepartmentEntity());

        verify(employeeRepository).save(employee);

        verify(activityLogService).logActivity(
                "SYSTEM",
                "CREATE",
                "EMPLOYEE",
                1L,
                "Created employee: Ali Khan"
        );
    }

    @Test
    void createEmployeeShouldThrowExceptionWhenDepartmentNotFound() {

        when(departmentRepository.findByNameIgnoreCase("Engineering"))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> employeeService.createEmployee(employee)
        );

        verify(employeeRepository, never()).save(any(Employee.class));
        verifyNoInteractions(activityLogService);
    }

    @Test
    void updateEmployeeShouldUpdateEmployeeAndLogActivity() {

        Employee updatedEmployee = new Employee();
        updatedEmployee.setName("Ahmed Khan");
        updatedEmployee.setEmail("ahmed@example.com");
        updatedEmployee.setDepartment("Engineering");
        updatedEmployee.setSalary(new BigDecimal("95000.00"));
        updatedEmployee.setJoiningDate(LocalDate.of(2025, 6, 1));

        when(employeeRepository.findById(1L))
                .thenReturn(Optional.of(employee));

        when(departmentRepository.findByNameIgnoreCase("Engineering"))
                .thenReturn(Optional.of(department));

        when(employeeRepository.save(employee))
                .thenReturn(employee);

        Employee result = employeeService.updateEmployee(1L, updatedEmployee);

        assertEquals("Ahmed Khan", result.getName());
        assertEquals("ahmed@example.com", result.getEmail());
        assertEquals(new BigDecimal("95000.00"), result.getSalary());
        assertEquals(department, result.getDepartmentEntity());

        verify(activityLogService).logActivity(
                "SYSTEM",
                "UPDATE",
                "EMPLOYEE",
                1L,
                "Updated employee: Ahmed Khan"
        );
    }

    @Test
    void deleteEmployeeShouldDeleteEmployeeAndLogActivity() {

        when(employeeRepository.findById(1L))
                .thenReturn(Optional.of(employee));

        employeeService.deleteEmployee(1L);

        InOrder inOrder = inOrder(activityLogService, employeeRepository);

        inOrder.verify(activityLogService).logActivity(
                "SYSTEM",
                "DELETE",
                "EMPLOYEE",
                1L,
                "Deleted employee: Ali Khan"
        );

        inOrder.verify(employeeRepository).delete(employee);
    }

    @Test
    void deleteEmployeeShouldKeepEmployeesWithPayrollHistory() {

        when(employeeRepository.findById(1L))
                .thenReturn(Optional.of(employee));
        when(payrollRepository.existsByEmployeeId(1L)).thenReturn(true);

        assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> employeeService.deleteEmployee(1L)
        );

        verify(employeeRepository, never()).delete(any());
        verifyNoInteractions(activityLogService);
    }

    @Test
    void createEmployeeShouldRejectEmailThatDiffersOnlyInCase() {

        employee.setEmail("ALI@example.com");
        when(employeeRepository.existsByEmailIgnoreCase("ALI@example.com"))
                .thenReturn(true);

        assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> employeeService.createEmployee(employee)
        );

        verify(employeeRepository, never()).save(employee);
    }
}
