
package com.businesspulse.demo.controller;

import com.businesspulse.demo.dto.ExpenseRequest;
import com.businesspulse.demo.entity.Expense;
import com.businesspulse.demo.service.ExpenseService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/expenses")
public class ExpenseController {

    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @GetMapping
    public List<Expense> getAllExpenses() {
        return expenseService.getAllExpenses();
    }

    @GetMapping("/active")
    public List<Expense> getActiveExpenses() {
        return expenseService.getActiveExpenses();
    }

    @GetMapping("/category/{categoryId}")
    public List<Expense> getExpensesByCategory(
            @PathVariable Long categoryId
    ) {
        return expenseService.getExpensesByCategory(categoryId);
    }

    @GetMapping("/{id}")
    public Expense getExpenseById(@PathVariable Long id) {
        return expenseService.getExpenseById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Expense createExpense(
            @Valid @RequestBody ExpenseRequest request
    ) {
        return expenseService.createExpense(request);
    }

    @PutMapping("/{id}")
    public Expense updateExpense(
            @PathVariable Long id,
            @Valid @RequestBody ExpenseRequest request
    ) {
        return expenseService.updateExpense(id, request);
    }

    @PatchMapping("/{id}/deactivate")
    public Expense deactivateExpense(@PathVariable Long id) {
        return expenseService.deactivateExpense(id);
    }

    @PatchMapping("/{id}/activate")
    public Expense activateExpense(@PathVariable Long id) {
        return expenseService.activateExpense(id);
    }
}
