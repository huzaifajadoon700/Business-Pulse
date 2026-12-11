
package com.businesspulse.demo.controller;

import com.businesspulse.demo.entity.Employee;
import com.businesspulse.demo.service.EmployeeService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/employees")
@Tag(
        name = "Employee Management",
        description = "APIs for managing employees in BusinessPulse"
)
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    // GET all employees
    @GetMapping
    @Operation(
            summary = "Get all employees",
            description = "Retrieves a list of all employees registered in BusinessPulse."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Employees retrieved successfully"
    )
    public List<Employee> getAllEmployees() {
        return employeeService.getAllEmployees();
    }

    // POST new employee
    @PostMapping
    @Operation(
            summary = "Create employee",
            description = "Creates a new employee with the provided information."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Employee created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid employee information"),
            @ApiResponse(responseCode = "404", description = "Department not found")
    })
    public Employee createEmployee(
            @Valid @RequestBody Employee employee) {

        return employeeService.createEmployee(employee);
    }

    // GET employee by ID
    @GetMapping("/{id}")
    @Operation(
            summary = "Get employee by ID",
            description = "Retrieves employee details using the employee ID."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Employee retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Employee not found")
    })
    public Employee getEmployeeById(
            @Parameter(description = "Unique employee ID", example = "1")
            @PathVariable Long id) {

        return employeeService.getEmployeeById(id);
    }

    // UPDATE employee
    @PutMapping("/{id}")
    @Operation(
            summary = "Update employee",
            description = "Updates an existing employee using the provided employee ID."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Employee updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid employee information"),
            @ApiResponse(responseCode = "404", description = "Employee or department not found")
    })
    public Employee updateEmployee(
            @Parameter(description = "Employee ID to update", example = "1")
            @PathVariable Long id,

            @Valid @RequestBody Employee employee) {

        return employeeService.updateEmployee(id, employee);
    }

    // DELETE employee
    @DeleteMapping("/{id}")
    @Operation(
            summary = "Delete employee",
            description = "Deletes an employee using the provided employee ID."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Employee deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Employee not found")
    })
    public String deleteEmployee(
            @Parameter(description = "Employee ID to delete", example = "1")
            @PathVariable Long id) {

        employeeService.deleteEmployee(id);

        return "Employee deleted successfully";
    }
}
