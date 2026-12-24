
package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.InventoryAdjustmentRequest;
import com.businesspulse.demo.dto.ProductCostRequest;
import com.businesspulse.demo.dto.ReorderSettingsRequest;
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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@Transactional
public class InventoryService {

    private static final Set<String> ADJUSTMENT_CATEGORIES = Set.of(
            "DAMAGED", "LOST", "COUNT_CORRECTION", "RETURNED", "OTHER");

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

        Product product = findForUpdate(request.productId());

        int change = request.quantityChange();

        if (change == 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Quantity change cannot be zero"
            );
        }

        if (change < 0 && request.unitCost() != null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unit cost can only be entered when adding stock"
            );
        }

        String category = normalizeCategory(request.category());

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

        BigDecimal unitCost = request.unitCost() != null
                ? request.unitCost()
                : product.getAverageCost();

        if (change > 0) {
            product.setAverageCost(InventoryCosting.averageAfterStockIn(
                    product.getAverageCost(),
                    previousQuantity,
                    change,
                    unitCost
            ));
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
        movement.setMovementType(InventoryMovement.ADJUSTMENT);
        movement.setAdjustmentCategory(category);
        movement.setUnitCost(unitCost);

        String performedBy = getCurrentUserEmail();
        movement.setPerformedBy(performedBy);

        InventoryMovement savedMovement =
                movementRepository.save(movement);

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

    public Product updateReorderSettings(
            Long productId, ReorderSettingsRequest request) {

        Product product = findForUpdate(productId);

        product.setLowStockThreshold(request.lowStockThreshold());
        product.setReorderQuantity(request.reorderQuantity());

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "UPDATE_REORDER_LEVEL",
                "INVENTORY",
                product.getId(),
                "Reorder level for " + product.getName()
                        + " (" + product.getSku() + ") set to "
                        + request.lowStockThreshold()
                        + (request.reorderQuantity() == null
                        ? ""
                        : ", reorder quantity " + request.reorderQuantity())
        );

        return product;
    }

    // Corrects a wrong or missing cost. Stock quantity does not change.
    public Product updateCost(Long productId, ProductCostRequest request) {

        Product product = findForUpdate(productId);
        BigDecimal previousCost = product.getAverageCost();

        product.setAverageCost(
                request.unitCost().setScale(4, RoundingMode.HALF_UP));

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "UPDATE_COST",
                "INVENTORY",
                product.getId(),
                "Cost price for " + product.getName()
                        + " (" + product.getSku() + "): "
                        + (previousCost == null
                        ? "not set"
                        : previousCost.toPlainString())
                        + " -> " + request.unitCost().toPlainString()
                        + ". Reason: " + request.reason().trim()
        );

        return product;
    }

    private Product findForUpdate(Long productId) {
        return productRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found"
                ));
    }

    private String normalizeCategory(String category) {

        if (category == null || category.isBlank()) {
            return "OTHER";
        }

        String normalized = category.trim().toUpperCase(Locale.ROOT);

        if (!ADJUSTMENT_CATEGORIES.contains(normalized)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid adjustment category"
            );
        }

        return normalized;
    }

    private String getCurrentUserEmail() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        return authentication != null && authentication.isAuthenticated()
                ? authentication.getName()
                : "SYSTEM";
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
