
package com.businesspulse.demo.repository;

import com.businesspulse.demo.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findBySkuIgnoreCase(String sku);

    boolean existsBySkuIgnoreCase(String sku);

    boolean existsBySkuIgnoreCaseAndIdNot(String sku, Long id);

    List<Product> findByActiveTrue();

    List<Product> findByCategoryIgnoreCase(String category);

    List<Product> findByStockQuantityLessThanEqual(Integer threshold);

    List<Product> findByNameContainingIgnoreCase(String name);
}
