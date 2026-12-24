package com.businesspulse.demo.repository;

import com.businesspulse.demo.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    @Query("""
        SELECT d.name, COUNT(e.id)
        FROM Employee e
        JOIN e.departmentEntity d
        GROUP BY d.id, d.name
        ORDER BY d.name
    """)
    List<Object[]> countEmployeesByDepartment();

    @Query("""
        SELECT COALESCE(SUM(e.salary), 0)
        FROM Employee e
    """)
    BigDecimal getTotalSalaryExpenditure();

    @Query("""
        SELECT d.name, COALESCE(SUM(e.salary), 0)
        FROM Employee e
        JOIN e.departmentEntity d
        GROUP BY d.id, d.name
        ORDER BY d.name
    """)
    List<Object[]> getSalaryByDepartment();
}