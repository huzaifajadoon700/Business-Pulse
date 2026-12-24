package com.businesspulse.demo.repository;

import com.businesspulse.demo.entity.Payroll;
import com.businesspulse.demo.entity.PayrollPayment;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PayrollRepository extends JpaRepository<Payroll, Long> {

    boolean existsByEmployeeId(Long employeeId);

    boolean existsByEmployeeIdAndPayYearAndPayMonth(
            Long employeeId, Integer payYear, Integer payMonth);

    @Query("""
            SELECT p FROM Payroll p
            WHERE (:year IS NULL OR p.payYear = :year)
              AND (:month IS NULL OR p.payMonth = :month)
            ORDER BY p.payYear DESC, p.payMonth DESC, p.employeeName
            """)
    List<Payroll> findByPeriod(
            @Param("year") Integer year,
            @Param("month") Integer month);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Payroll p WHERE p.id = :id")
    Optional<Payroll> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT COALESCE(SUM(p.paidAmount), 0) FROM Payroll p")
    BigDecimal getTotalPaid();

    @Query("SELECT p FROM Payroll p WHERE p.status <> 'DRAFT'")
    List<Payroll> findProcessed();

    @Query("""
            SELECT p FROM PayrollPayment p
            JOIN FETCH p.payroll
            WHERE p.paymentDate <= :to
            """)
    List<PayrollPayment> findPaymentsUntil(@Param("to") LocalDate to);
}
