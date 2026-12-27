
package com.businesspulse.demo.controller;

import com.businesspulse.demo.entity.Department;
import com.businesspulse.demo.repository.DepartmentRepository;
import com.businesspulse.demo.repository.EmployeeRepository;
import com.businesspulse.demo.service.ActivityLogService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/departments")
@Tag(
        name = "Department Management",
        description = "APIs for creating, retrieving, updating, and deleting departments."
)
public class DepartmentController {

    private final DepartmentRepository departmentRepository;
    private final ActivityLogService activityLogService;
    private final EmployeeRepository employeeRepository;

    public DepartmentController(
            DepartmentRepository departmentRepository,
            ActivityLogService activityLogService,
            EmployeeRepository employeeRepository) {
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
        this.activityLogService = activityLogService;
    }

    @GetMapping
    @Operation(
            summary = "Get all departments",
            description = "Retrieves a list of all departments."
    )
    @ApiResponse(responseCode = "200", description = "Departments retrieved successfully")
    public List<Department> getAllDepartments() {
        return departmentRepository.findAll();
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Get department by ID",
            description = "Retrieves a specific department using its ID."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Department retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Department not found")
    })
    public Department getDepartmentById(
            @Parameter(description = "ID of the department", example = "1")
            @PathVariable Long id) {

        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Department not found"
                ));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            summary = "Create department",
            description = "Creates a new department. Department names must be unique."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Department created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid department data"),
            @ApiResponse(responseCode = "409", description = "Department already exists")
    })
    public Department createDepartment(@Valid @RequestBody Department department) {

        if (departmentRepository.existsByNameIgnoreCase(department.getName().trim())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Department already exists"
            );
        }

        department.setName(department.getName().trim());

        Department saved = departmentRepository.save(department);

        activityLogService.logActivity(
                "CREATE",
                "DEPARTMENT",
                saved.getId(),
                "Created department: " + saved.getName()
        );

        return saved;
    }

    @PutMapping("/{id}")
    @Transactional
    @Operation(
            summary = "Update department",
            description = "Updates the name and description of an existing department."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Department updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid department data"),
            @ApiResponse(responseCode = "404", description = "Department not found"),
            @ApiResponse(responseCode = "409", description = "Department name already exists")
    })
    public Department updateDepartment(
            @Parameter(description = "ID of the department to update", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody Department updatedDepartment) {

        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Department not found"
                ));

        String newName = updatedDepartment.getName().trim();

        boolean duplicate = departmentRepository.existsByNameIgnoreCase(newName)
                && !department.getName().equalsIgnoreCase(newName);

        if (duplicate) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Department name already exists"
            );
        }

        department.setName(newName);
        department.setDescription(updatedDepartment.getDescription());

        Department saved = departmentRepository.save(department);
        employeeRepository.renameDepartment(saved.getId(), saved.getName());

        activityLogService.logActivity(
                "UPDATE",
                "DEPARTMENT",
                saved.getId(),
                "Updated department: " + saved.getName()
        );

        return saved;
    }

    @DeleteMapping("/{id}")
    @Operation(
            summary = "Delete department",
            description = "Deletes an existing department using its ID."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Department deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Department not found")
    })
    public void deleteDepartment(
            @Parameter(description = "ID of the department to delete", example = "1")
            @PathVariable Long id) {

        if (!departmentRepository.existsById(id)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Department not found"
            );
        }

        if (employeeRepository.existsByDepartmentEntityId(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This department has employees. Move them to another department first."
            );
        }

        departmentRepository.deleteById(id);

        activityLogService.logActivity(
                "DELETE",
                "DEPARTMENT",
                id,
                "Deleted department #" + id
        );
    }
}
