
package com.businesspulse.demo.repository;

import com.businesspulse.demo.entity.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    List<Supplier> findAllByOrderByCreatedAtDesc();

    List<Supplier> findByActiveTrueOrderByNameAsc();

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
}
