
package com.businesspulse.demo.controller;

import com.businesspulse.demo.repository.EmployeeRepository;
import com.businesspulse.demo.entity.Department;
import com.businesspulse.demo.repository.DepartmentRepository;
import com.businesspulse.demo.service.ActivityLogService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DepartmentControllerTest {

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private ActivityLogService activityLogService;

    @Mock
    private EmployeeRepository employeeRepository;

    @InjectMocks
    private DepartmentController departmentController;

    private Department department;

    @BeforeEach
    void setUp() {
        department = new Department();
        department.setId(1L);
        department.setName("Engineering");
        department.setDescription("Engineering Department");
    }

    @Test
    void getAllDepartmentsShouldReturnAllDepartments() {

        when(departmentRepository.findAll())
                .thenReturn(List.of(department));

        List<Department> result = departmentController.getAllDepartments();

        assertEquals(1, result.size());
        assertEquals("Engineering", result.get(0).getName());

        verify(departmentRepository).findAll();
    }

    @Test
    void getDepartmentByIdShouldReturnDepartment() {

        when(departmentRepository.findById(1L))
                .thenReturn(Optional.of(department));

        Department result = departmentController.getDepartmentById(1L);

        assertNotNull(result);
        assertEquals("Engineering", result.getName());

        verify(departmentRepository).findById(1L);
    }

    @Test
    void getDepartmentByIdShouldThrowNotFoundWhenMissing() {

        when(departmentRepository.findById(99L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> departmentController.getDepartmentById(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void createDepartmentShouldSaveDepartment() {

        Department newDepartment = new Department();
        newDepartment.setName("  Marketing  ");
        newDepartment.setDescription("Marketing Department");

        when(departmentRepository.existsByNameIgnoreCase("Marketing"))
                .thenReturn(false);

        when(departmentRepository.save(any(Department.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Department result = departmentController.createDepartment(newDepartment);

        assertEquals("Marketing", result.getName());
        assertEquals("Marketing Department", result.getDescription());

        verify(departmentRepository).save(newDepartment);
    }

    @Test
    void createDepartmentShouldRejectDuplicateName() {

        Department newDepartment = new Department();
        newDepartment.setName("Engineering");

        when(departmentRepository.existsByNameIgnoreCase("Engineering"))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> departmentController.createDepartment(newDepartment)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(departmentRepository, never()).save(any(Department.class));
    }

    @Test
    void updateDepartmentShouldUpdateExistingDepartment() {

        Department updatedDepartment = new Department();
        updatedDepartment.setName("Software Engineering");
        updatedDepartment.setDescription("Updated description");

        when(departmentRepository.findById(1L))
                .thenReturn(Optional.of(department));

        when(departmentRepository.existsByNameIgnoreCase("Software Engineering"))
                .thenReturn(false);

        when(departmentRepository.save(department))
                .thenReturn(department);

        Department result = departmentController.updateDepartment(1L, updatedDepartment);

        assertEquals("Software Engineering", result.getName());
        assertEquals("Updated description", result.getDescription());

        verify(departmentRepository).save(department);
        verify(employeeRepository).renameDepartment(1L, "Software Engineering");
    }

    @Test
    void updateDepartmentShouldRejectDuplicateName() {

        Department updatedDepartment = new Department();
        updatedDepartment.setName("Marketing");

        when(departmentRepository.findById(1L))
                .thenReturn(Optional.of(department));

        when(departmentRepository.existsByNameIgnoreCase("Marketing"))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> departmentController.updateDepartment(1L, updatedDepartment)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(departmentRepository, never()).save(any(Department.class));
    }

    @Test
    void updateDepartmentShouldAllowKeepingSameName() {

        Department updatedDepartment = new Department();
        updatedDepartment.setName("ENGINEERING");
        updatedDepartment.setDescription("Updated description");

        when(departmentRepository.findById(1L))
                .thenReturn(Optional.of(department));

        when(departmentRepository.existsByNameIgnoreCase("ENGINEERING"))
                .thenReturn(true);

        when(departmentRepository.save(department))
                .thenReturn(department);

        Department result = departmentController.updateDepartment(1L, updatedDepartment);

        assertEquals("ENGINEERING", result.getName());
        assertEquals("Updated description", result.getDescription());

        verify(departmentRepository).save(department);
    }

    @Test
    void updateDepartmentShouldThrowNotFoundWhenMissing() {

        Department updatedDepartment = new Department();
        updatedDepartment.setName("Marketing");

        when(departmentRepository.findById(99L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> departmentController.updateDepartment(99L, updatedDepartment)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(departmentRepository, never()).save(any(Department.class));
    }

    @Test
    void deleteDepartmentShouldDeleteExistingDepartment() {

        when(departmentRepository.existsById(1L))
                .thenReturn(true);

        departmentController.deleteDepartment(1L);

        verify(departmentRepository).deleteById(1L);
    }

    @Test
    void deleteDepartmentShouldThrowNotFoundWhenMissing() {

        when(departmentRepository.existsById(99L))
                .thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> departmentController.deleteDepartment(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(departmentRepository, never()).deleteById(99L);
    }

    @Test
    void deleteDepartmentShouldRefuseWhenItHasEmployees() {

        when(departmentRepository.existsById(1L)).thenReturn(true);
        when(employeeRepository.existsByDepartmentEntityId(1L)).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> departmentController.deleteDepartment(1L)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(departmentRepository, never()).deleteById(1L);
    }
}
