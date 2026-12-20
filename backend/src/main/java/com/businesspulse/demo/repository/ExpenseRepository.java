
package com.businesspulse.demo.repository;

import com.businesspulse.demo.entity.Expense;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    List<Expense> findAllByOrderByExpenseDateDescIdDesc();

    List<Expense> findByActiveTrueOrderByExpenseDateDescIdDesc();

    List<Expense> findByCategoryIdOrderByExpenseDateDesc(Long categoryId);

    List<Expense> findByActiveTrueAndCategoryIdOrderByExpenseDateDesc(
            Long categoryId
    );
}
