
package com.businesspulse.demo.repository;

import com.businesspulse.demo.entity.PurchaseOrder;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PurchaseOrderRepository
        extends JpaRepository<PurchaseOrder, Long> {

    @Override
    @EntityGraph(attributePaths = {
            "supplier",
            "items",
            "items.product",
            "items.product.category"
    })
    List<PurchaseOrder> findAll();

    @Override
    @EntityGraph(attributePaths = {
            "supplier",
            "items",
            "items.product",
            "items.product.category"
    })
    Optional<PurchaseOrder> findById(Long id);
}
