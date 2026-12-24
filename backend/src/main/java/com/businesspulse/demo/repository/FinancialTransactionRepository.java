package com.businesspulse.demo.repository;

import com.businesspulse.demo.entity.FinancialTransaction;
import com.businesspulse.demo.entity.FinancialTransactionType;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface FinancialTransactionRepository
        extends JpaRepository<FinancialTransaction, Long> {

    List<FinancialTransaction> findByTransactionDateLessThanEqual(LocalDate to);

    List<FinancialTransaction> findByTypeAndTransactionDateBetween(
            FinancialTransactionType type, LocalDate from, LocalDate to);
}
