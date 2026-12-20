
package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.ExpenseCategoryRequest;
import com.businesspulse.demo.entity.ExpenseCategory;
import com.businesspulse.demo.exception.ResourceNotFoundException;
import com.businesspulse.demo.repository.ExpenseCategoryRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

@Service
public class ExpenseCategoryService {

    private final ExpenseCategoryRepository categoryRepository;
    private final ActivityLogService activityLogService;

    public ExpenseCategoryService(
            ExpenseCategoryRepository categoryRepository,
            ActivityLogService activityLogService
    ) {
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
    public List<ExpenseCategory> getAllCategories() {
        return categoryRepository.findAllByOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public List<ExpenseCategory> getActiveCategories() {
        return categoryRepository.findByActiveTrueOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public ExpenseCategory getCategoryById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Expense category not found with id: " + id
                        )
                );
    }

    @Transactional
    public ExpenseCategory createCategory(ExpenseCategoryRequest request) {

        String name = request.getName().trim();

        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Expense category already exists"
            );
        }

        ExpenseCategory category = new ExpenseCategory();
        applyRequest(category, request);

        ExpenseCategory saved = categoryRepository.save(category);

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "CREATE",
                "EXPENSE_CATEGORY",
                saved.getId(),
                "Created expense category: " + saved.getName()
        );

        return saved;
    }

    @Transactional
    public ExpenseCategory updateCategory(
            Long id,
            ExpenseCategoryRequest request
    ) {
        ExpenseCategory category = getCategoryById(id);

        if (Boolean.FALSE.equals(category.getActive())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Inactive category cannot be updated"
            );
        }

        String name = request.getName().trim();

        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another expense category with this name already exists"
            );
        }

        applyRequest(category, request);

        ExpenseCategory saved = categoryRepository.save(category);

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "UPDATE",
                "EXPENSE_CATEGORY",
                saved.getId(),
                "Updated expense category: " + saved.getName()
        );

        return saved;
    }

    @Transactional
    public ExpenseCategory deactivateCategory(Long id) {
        ExpenseCategory category = getCategoryById(id);

        if (Boolean.FALSE.equals(category.getActive())) {
            return category;
        }

        category.setActive(false);

        ExpenseCategory saved = categoryRepository.save(category);

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "DEACTIVATE",
                "EXPENSE_CATEGORY",
                saved.getId(),
                "Deactivated expense category: " + saved.getName()
        );

        return saved;
    }

    @Transactional
    public ExpenseCategory activateCategory(Long id) {
        ExpenseCategory category = getCategoryById(id);

        if (Boolean.TRUE.equals(category.getActive())) {
            return category;
        }

        category.setActive(true);

        ExpenseCategory saved = categoryRepository.save(category);

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "ACTIVATE",
                "EXPENSE_CATEGORY",
                saved.getId(),
                "Activated expense category: " + saved.getName()
        );

        return saved;
    }

    private void applyRequest(
            ExpenseCategory category,
            ExpenseCategoryRequest request
    ) {
        category.setName(request.getName().trim());

        category.setDescription(
                request.getDescription() == null ||
                        request.getDescription().isBlank()
                        ? null
                        : request.getDescription().trim()
        );
    }
}
