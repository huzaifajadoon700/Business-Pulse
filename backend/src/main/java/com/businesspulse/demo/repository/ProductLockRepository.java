package com.businesspulse.demo.repository;

import com.businesspulse.demo.entity.Product;

import java.util.Optional;

public interface ProductLockRepository {

    // Locks the product row and returns its latest stock and cost.
    // Must be called inside a transaction.
    Optional<Product> findByIdForUpdate(Long id);
}
