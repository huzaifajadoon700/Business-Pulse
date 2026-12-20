
package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.ExpenseRequest;
import com.businesspulse.demo.entity.Expense;
import com.businesspulse.demo.entity.ExpenseCategory;
import com.businesspulse.demo.exception.ResourceNotFoundException;
import com.businesspulse.demo.repository.ExpenseCategoryRepository;
import com.businesspulse.demo.repository.ExpenseRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

@Service
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final ExpenseCategoryRepository categoryRepository;
    private final ActivityLogService activityLogService;

    public ExpenseService(
            ExpenseRepository expenseRepository,
            ExpenseCategoryRepository categoryRepository,
            ActivityLogService activityLogService
    ) {
        this.expenseRepository = expenseRepository;
        this.categoryRepository = categoryRepository;
        this.activityLogService = activityLogService;
    }

    private String getCurrentUserEmail() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        return authentication != null
                ? authentication.getName()
                : "SYSTEM";
    }

    @Transactional(readOnly = true)
    public List<Expense> getAllExpenses() {
        return expenseRepository.findAllByOrderByExpenseDateDescIdDesc();
    }

    @Transactional(readOnly = true)
    public List<Expense> getActiveExpenses() {
        return expenseRepository.findByActiveTrueOrderByExpenseDateDescIdDesc();
    }

    @Transactional(readOnly = true)
    public List<Expense> getExpensesByCategory(Long categoryId) {
        if (!categoryRepository.existsById(categoryId)) {
            throw new ResourceNotFoundException(
                    "Expense category not found with id: " + categoryId
            );
        }

        return expenseRepository
                .findByCategoryIdOrderByExpenseDateDesc(categoryId);
    }

    @Transactional(readOnly = true)
    public Expense getExpenseById(Long id) {
        return expenseRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Expense not found with id: " + id
                        )
                );
    }

    @Transactional
    public Expense createExpense(ExpenseRequest request) {
        Expense expense = new Expense();

        applyRequest(expense, request);

        expense.setActive(true);

        Expense saved = expenseRepository.save(expense);

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "CREATE",
                "EXPENSE",
                saved.getId(),
                "Created expense of amount: " + saved.getAmount()
        );

        return saved;
    }

    @Transactional
    public Expense updateExpense(Long id, ExpenseRequest request) {
        Expense expense = getExpenseById(id);

        if (Boolean.FALSE.equals(expense.getActive())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Inactive expense cannot be updated"
            );
        }

        applyRequest(expense, request);

        Expense saved = expenseRepository.save(expense);

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "UPDATE",
                "EXPENSE",
                saved.getId(),
                "Updated expense: " + saved.getId()
        );

        return saved;
    }

    @Transactional
    public Expense deactivateExpense(Long id) {
        Expense expense = getExpenseById(id);

        if (Boolean.FALSE.equals(expense.getActive())) {
            return expense;
        }

        expense.setActive(false);

        Expense saved = expenseRepository.save(expense);

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "DEACTIVATE",
                "EXPENSE",
                saved.getId(),
                "Deactivated expense: " + saved.getId()
        );

        return saved;
    }

    @Transactional
    public Expense activateExpense(Long id) {
        Expense expense = getExpenseById(id);

        if (Boolean.TRUE.equals(expense.getActive())) {
            return expense;
        }

        expense.setActive(true);

        Expense saved = expenseRepository.save(expense);

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "ACTIVATE",
                "EXPENSE",
                saved.getId(),
                "Activated expense: " + saved.getId()
        );

        return saved;
    }

    private void applyRequest(
            Expense expense,
            ExpenseRequest request
    ) {
        ExpenseCategory category = categoryRepository
                .findById(request.getCategoryId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Expense category not found with id: " +
                                        request.getCategoryId()
                        )
                );

        if (Boolean.FALSE.equals(category.getActive())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot assign an inactive expense category"
            );
        }

        expense.setCategory(category);
        expense.setAmount(request.getAmount());
        expense.setExpenseDate(request.getExpenseDate());
        expense.setPaymentMethod(request.getPaymentMethod().trim());

        expense.setReferenceNumber(clean(request.getReferenceNumber()));
        expense.setDescription(clean(request.getDescription()));
    }

    private String clean(String value) {
        return value == null || value.isBlank()
                ? null
                : value.trim();
    }
}
