
package com.businesspulse.demo.service;

import com.businesspulse.demo.entity.Employee;
import com.businesspulse.demo.entity.Department;
import com.businesspulse.demo.repository.EmployeeRepository;
import com.businesspulse.demo.repository.DepartmentRepository;
import com.businesspulse.demo.repository.PayrollRepository;
import com.businesspulse.demo.exception.ResourceNotFoundException;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final ActivityLogService activityLogService;
    private final PayrollRepository payrollRepository;

    public EmployeeService(
            EmployeeRepository employeeRepository,
            DepartmentRepository departmentRepository,
            ActivityLogService activityLogService,
            PayrollRepository payrollRepository) {

        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.activityLogService = activityLogService;
        this.payrollRepository = payrollRepository;
    }

    // Get all employees
    public List<Employee> getAllEmployees() {
        return employeeRepository.findAll();
    }

    // Get authenticated user's email
    private String getCurrentUserEmail() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null && authentication.isAuthenticated()) {
            return authentication.getName();
        }

        return "SYSTEM";
    }

    private ResponseStatusException duplicateEmail() {
        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                "An employee with this email already exists"
        );
    }

    // Add employee
    public Employee createEmployee(Employee employee) {

        if (employeeRepository.existsByEmailIgnoreCase(employee.getEmail())) {
            throw duplicateEmail();
        }

        Department department = departmentRepository
                .findByNameIgnoreCase(employee.getDepartment())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Department not found: " + employee.getDepartment()
                ));

        employee.setDepartment(department.getName());
        employee.setDepartmentEntity(department);

        Employee savedEmployee = employeeRepository.save(employee);

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "CREATE",
                "EMPLOYEE",
                savedEmployee.getId(),
                "Created employee: " + savedEmployee.getName()
        );

        return savedEmployee;
    }

    // Get employee by ID
    public Employee getEmployeeById(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Employee not found with ID: " + id
                        ));
    }

    // Update employee
    public Employee updateEmployee(Long id, Employee updatedEmployee) {

        Employee employee = getEmployeeById(id);

        if (employeeRepository.existsByEmailIgnoreCaseAndIdNot(
                updatedEmployee.getEmail(), id)) {
            throw duplicateEmail();
        }

        Department department = departmentRepository
                .findByNameIgnoreCase(updatedEmployee.getDepartment())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Department not found: " + updatedEmployee.getDepartment()
                ));

        employee.setName(updatedEmployee.getName());
        employee.setEmail(updatedEmployee.getEmail());
        employee.setDepartment(department.getName());
        employee.setDepartmentEntity(department);
        employee.setSalary(updatedEmployee.getSalary());
        employee.setJoiningDate(updatedEmployee.getJoiningDate());

        Employee savedEmployee = employeeRepository.save(employee);

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "UPDATE",
                "EMPLOYEE",
                savedEmployee.getId(),
                "Updated employee: " + savedEmployee.getName()
        );

        return savedEmployee;
    }

    // Delete employee
    public void deleteEmployee(Long id) {

        Employee employee = getEmployeeById(id);

        // Payroll history must stay complete
        if (payrollRepository.existsByEmployeeId(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This employee has payroll records and cannot be deleted"
            );
        }

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "DELETE",
                "EMPLOYEE",
                employee.getId(),
                "Deleted employee: " + employee.getName()
        );

        employeeRepository.delete(employee);
    }
}
