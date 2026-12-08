
package com.businesspulse.demo.controller;

import com.businesspulse.demo.entity.Employee;
import com.businesspulse.demo.repository.EmployeeRepository;

import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/dashboard")
@CrossOrigin(origins = "http://localhost:5173")
public class DashboardController {

    private final EmployeeRepository employeeRepository;

    public DashboardController(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    @GetMapping("/summary")
    public Map<String, Object> getDashboardSummary() {

        List<Employee> employees = employeeRepository.findAll();

        Map<String, Long> departmentBreakdown = employees.stream()
                .filter(employee -> employee.getDepartment() != null)
                .collect(Collectors.groupingBy(
                        Employee::getDepartment,
                        Collectors.counting()
                ));

        return Map.of(
                "totalEmployees", employeeRepository.count(),
                "totalDepartments", departmentBreakdown.size(),
                "departmentBreakdown", departmentBreakdown
        );
    }
}
