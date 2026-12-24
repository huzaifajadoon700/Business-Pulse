
package com.businesspulse.demo.repository;

import com.businesspulse.demo.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository
        extends JpaRepository<Product, Long>, ProductLockRepository {

    Optional<Product> findBySkuIgnoreCase(String sku);

    boolean existsBySkuIgnoreCase(String sku);

    boolean existsBySkuIgnoreCaseAndIdNot(String sku, Long id);

    List<Product> findByActiveTrue();

    List<Product> findByCategoryId(Long categoryId);

    List<Product> findByNameContainingIgnoreCase(String name);

    boolean existsByCategoryId(Long categoryId);

    @Query("""
            SELECT p FROM Product p
            WHERE p.active = true
            AND p.stockQuantity <= p.lowStockThreshold
            ORDER BY p.stockQuantity ASC
            """)
    List<Product> findLowStockProducts();
}
