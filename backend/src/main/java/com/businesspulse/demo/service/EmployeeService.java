package com.businesspulse.demo.service;

import com.businesspulse.demo.entity.Employee;
import com.businesspulse.demo.entity.Department;
import com.businesspulse.demo.repository.EmployeeRepository;
import com.businesspulse.demo.repository.DepartmentRepository;
import com.businesspulse.demo.exception.ResourceNotFoundException;

import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;

    public EmployeeService(
            EmployeeRepository employeeRepository,
            DepartmentRepository departmentRepository) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
    }

    // Get all employees
    public List<Employee> getAllEmployees() {
        return employeeRepository.findAll();
    }

    // Add employee
    public Employee createEmployee(Employee employee) {

        Department department = departmentRepository
                .findByNameIgnoreCase(employee.getDepartment())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Department not found: " + employee.getDepartment()
                ));

        employee.setDepartmentEntity(department);

        return employeeRepository.save(employee);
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

        Department department = departmentRepository
                .findByNameIgnoreCase(updatedEmployee.getDepartment())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Department not found: " + updatedEmployee.getDepartment()
                ));

        employee.setName(updatedEmployee.getName());
        employee.setEmail(updatedEmployee.getEmail());
        employee.setDepartment(updatedEmployee.getDepartment());
        employee.setDepartmentEntity(department);
        employee.setSalary(updatedEmployee.getSalary());
        employee.setJoiningDate(updatedEmployee.getJoiningDate());

        return employeeRepository.save(employee);
    }

    // Delete employee
    public void deleteEmployee(Long id) {
        Employee employee = getEmployeeById(id);
        employeeRepository.delete(employee);
    }
}