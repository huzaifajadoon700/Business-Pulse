package com.businesspulse.demo.repository;

import com.businesspulse.demo.entity.Product;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

import java.util.Optional;

public class ProductLockRepositoryImpl implements ProductLockRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Optional<Product> findByIdForUpdate(Long id) {

        Product product = entityManager.find(Product.class, id);

        if (product == null) {
            return Optional.empty();
        }

        // The product may already be loaded with an old stock quantity
        // (for example through an order item). A locking query alone would
        // return that old copy, so save pending changes and re-read the row.
        entityManager.flush();
        entityManager.refresh(product, LockModeType.PESSIMISTIC_WRITE);

        return Optional.of(product);
    }
}
