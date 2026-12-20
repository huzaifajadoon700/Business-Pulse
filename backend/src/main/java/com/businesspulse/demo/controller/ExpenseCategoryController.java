
package com.businesspulse.demo.controller;

import com.businesspulse.demo.dto.ExpenseCategoryRequest;
import com.businesspulse.demo.entity.ExpenseCategory;
import com.businesspulse.demo.service.ExpenseCategoryService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/expense-categories")
public class ExpenseCategoryController {

    private final ExpenseCategoryService categoryService;

    public ExpenseCategoryController(
            ExpenseCategoryService categoryService
    ) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public List<ExpenseCategory> getAllCategories() {
        return categoryService.getAllCategories();
    }

    @GetMapping("/active")
    public List<ExpenseCategory> getActiveCategories() {
        return categoryService.getActiveCategories();
    }

    @GetMapping("/{id}")
    public ExpenseCategory getCategoryById(@PathVariable Long id) {
        return categoryService.getCategoryById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseCategory createCategory(
            @Valid @RequestBody ExpenseCategoryRequest request
    ) {
        return categoryService.createCategory(request);
    }

    @PutMapping("/{id}")
    public ExpenseCategory updateCategory(
            @PathVariable Long id,
            @Valid @RequestBody ExpenseCategoryRequest request
    ) {
        return categoryService.updateCategory(id, request);
    }

    @PatchMapping("/{id}/deactivate")
    public ExpenseCategory deactivateCategory(@PathVariable Long id) {
        return categoryService.deactivateCategory(id);
    }

    @PatchMapping("/{id}/activate")
    public ExpenseCategory activateCategory(@PathVariable Long id) {
        return categoryService.activateCategory(id);
    }
}
