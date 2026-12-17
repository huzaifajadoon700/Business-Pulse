
package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.InventoryAdjustmentRequest;
import com.businesspulse.demo.entity.InventoryMovement;
import com.businesspulse.demo.entity.Product;
import com.businesspulse.demo.repository.InventoryMovementRepository;
import com.businesspulse.demo.repository.ProductRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class InventoryService {

    private final ProductRepository productRepository;
    private final InventoryMovementRepository movementRepository;
    private final ActivityLogService activityLogService;
    private final NotificationService notificationService;

    public InventoryService(
            ProductRepository productRepository,
            InventoryMovementRepository movementRepository,
            ActivityLogService activityLogService,
            NotificationService notificationService
    ) {
        this.productRepository = productRepository;
        this.movementRepository = movementRepository;
        this.activityLogService = activityLogService;
        this.notificationService = notificationService;
    }

    public InventoryMovement adjustStock(
            InventoryAdjustmentRequest request
    ) {

        Product product = productRepository
                .findByIdForUpdate(request.productId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found"
                ));

        int change = request.quantityChange();

        if (change == 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Quantity change cannot be zero"
            );
        }

        int previousQuantity = product.getStockQuantity() == null
                ? 0
                : product.getStockQuantity();

        int newQuantity = previousQuantity + change;

        if (newQuantity < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Insufficient stock. Available quantity: "
                            + previousQuantity
            );
        }

        product.setStockQuantity(newQuantity);
        productRepository.save(product);

        // Generate low-stock notification when threshold is reached.
        notificationService.createLowStockAlert(product);

        String reason = request.reason() == null
                ? "Manual stock adjustment"
                : request.reason().trim();

        if (reason.isBlank()) {
            reason = "Manual stock adjustment";
        }

        InventoryMovement movement = new InventoryMovement();
        movement.setProduct(product);
        movement.setQuantityChange(change);
        movement.setPreviousQuantity(previousQuantity);
        movement.setNewQuantity(newQuantity);
        movement.setReason(reason);

        InventoryMovement savedMovement =
                movementRepository.save(movement);

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String performedBy = authentication != null
                && authentication.isAuthenticated()
                ? authentication.getName()
                : "SYSTEM";

        activityLogService.logActivity(
                performedBy,
                "STOCK_ADJUSTMENT",
                "INVENTORY",
                product.getId(),
                "Stock adjusted for " + product.getName()
                        + " (" + product.getSku() + "): "
                        + previousQuantity + " -> " + newQuantity
                        + ". Reason: " + reason
        );

        return savedMovement;
    }

    @Transactional(readOnly = true)
    public List<InventoryMovement> getProductHistory(Long productId) {

        if (!productRepository.existsById(productId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Product not found"
            );
        }

        return movementRepository
                .findByProductIdOrderByCreatedAtDesc(productId);
    }

    @Transactional(readOnly = true)
    public List<InventoryMovement> getAllHistory() {
        return movementRepository.findAllByOrderByCreatedAtDesc();
    }
}
