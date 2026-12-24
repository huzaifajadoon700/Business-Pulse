
package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.*;
import com.businesspulse.demo.entity.*;
import com.businesspulse.demo.exception.ResourceNotFoundException;
import com.businesspulse.demo.repository.*;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class PurchaseOrderService {

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final SupplierRepository supplierRepository;
    private final ProductRepository productRepository;
    private final InventoryMovementRepository inventoryMovementRepository;
    private final ActivityLogService activityLogService;
    private final NotificationService notificationService;

    public PurchaseOrderService(
            PurchaseOrderRepository purchaseOrderRepository,
            SupplierRepository supplierRepository,
            ProductRepository productRepository,
            InventoryMovementRepository inventoryMovementRepository,
            ActivityLogService activityLogService,
            NotificationService notificationService
    ) {
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.supplierRepository = supplierRepository;
        this.productRepository = productRepository;
        this.inventoryMovementRepository = inventoryMovementRepository;
        this.activityLogService = activityLogService;
        this.notificationService = notificationService;
    }

    private String getCurrentUserEmail() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        return authentication != null
                ? authentication.getName()
                : "SYSTEM";
    }

    @Transactional(readOnly = true)
    public List<PurchaseOrder> getAllPurchases() {
        return purchaseOrderRepository.findAll();
    }

    @Transactional(readOnly = true)
    public PurchaseOrder getPurchaseById(Long id) {
        return purchaseOrderRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Purchase order not found with id: " + id
                        )
                );
    }

    @Transactional
    public PurchaseOrder createPurchaseOrder(
            PurchaseOrderRequest request
    ) {
        Supplier supplier = supplierRepository.findById(
                request.getSupplierId()
        ).orElseThrow(() ->
                new ResourceNotFoundException(
                        "Supplier not found with id: " + request.getSupplierId()
                )
        );

        if (Boolean.FALSE.equals(supplier.getActive())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot create purchase for inactive supplier"
            );
        }

        Set<Long> productIds = new HashSet<>();

        PurchaseOrder order = new PurchaseOrder();
        order.setSupplier(supplier);
        order.setStatus("ORDERED");
        order.setNotes(clean(request.getNotes()));

        BigDecimal total = BigDecimal.ZERO;

        for (PurchaseOrderItemRequest itemRequest : request.getItems()) {

            if (!productIds.add(itemRequest.getProductId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Duplicate product in purchase order"
                );
            }

            Product product = productRepository.findById(
                    itemRequest.getProductId()
            ).orElseThrow(() ->
                    new ResourceNotFoundException(
                            "Product not found with id: "
                                    + itemRequest.getProductId()
                    )
            );

            if (Boolean.FALSE.equals(product.getActive())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Inactive product cannot be purchased: "
                                + product.getName()
                );
            }

            PurchaseOrderItem item = new PurchaseOrderItem();
            item.setProduct(product);
            item.setQuantityOrdered(itemRequest.getQuantity());
            item.setQuantityReceived(0);
            item.setUnitCost(itemRequest.getUnitCost());

            BigDecimal lineTotal = itemRequest.getUnitCost()
                    .multiply(BigDecimal.valueOf(itemRequest.getQuantity()));

            item.setLineTotal(lineTotal);

            order.addItem(item);
            total = total.add(lineTotal);
        }

        order.setTotalAmount(total);

        PurchaseOrder saved = purchaseOrderRepository.save(order);

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "CREATE",
                "PURCHASE",
                saved.getId(),
                "Created purchase order #" + saved.getId()
                        + " for supplier " + supplier.getName()
        );

        notificationService.create(
                "Purchase Order Created",
                "Purchase order #" + saved.getId()
                        + " has been created.",
                "PURCHASE",
                saved.getId()
        );

        return getPurchaseById(saved.getId());
    }

    @Transactional
    public PurchaseOrder receiveItems(
            Long purchaseId,
            PurchaseReceiveRequest request
    ) {
        PurchaseOrder order = lockPurchase(purchaseId);

        if ("CANCELLED".equals(order.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cancelled purchase cannot receive items"
            );
        }

        if ("RECEIVED".equals(order.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Purchase order is already fully received"
            );
        }

        Set<Long> receivedItemIds = new HashSet<>();

        for (PurchaseReceiveItemRequest receiveRequest
                : request.getItems()) {

            if (!receivedItemIds.add(receiveRequest.getItemId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Duplicate purchase item in receiving request"
                );
            }

            PurchaseOrderItem item = order.getItems().stream()
                    .filter(existing ->
                            existing.getId().equals(receiveRequest.getItemId())
                    )
                    .findFirst()
                    .orElseThrow(() ->
                            new ResponseStatusException(
                                    HttpStatus.BAD_REQUEST,
                                    "Purchase item does not belong to this order"
                            )
                    );

            int remaining = item.getQuantityOrdered()
                    - item.getQuantityReceived();

            int quantityToReceive = receiveRequest.getQuantity();

            if (quantityToReceive > remaining) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Cannot receive more than remaining quantity for "
                                + item.getProduct().getName()
                                + ". Remaining: " + remaining
                );
            }

            Product product = productRepository.findByIdForUpdate(
                    item.getProduct().getId()
            ).orElseThrow(() ->
                    new ResourceNotFoundException(
                            "Product not found with id: "
                                    + item.getProduct().getId()
                    )
            );

            int previousQuantity = product.getStockQuantity();
            int newQuantity = previousQuantity + quantityToReceive;

            product.setAverageCost(InventoryCosting.averageAfterStockIn(
                    product.getAverageCost(),
                    previousQuantity,
                    quantityToReceive,
                    item.getUnitCost()
            ));
            product.setStockQuantity(newQuantity);
            productRepository.save(product);

            item.setQuantityReceived(
                    item.getQuantityReceived() + quantityToReceive
            );

            InventoryMovement movement = new InventoryMovement();
            movement.setProduct(product);
            movement.setQuantityChange(quantityToReceive);
            movement.setPreviousQuantity(previousQuantity);
            movement.setNewQuantity(newQuantity);
            movement.setReason(
                    "Purchase Order #" + order.getId() + " received"
            );
            movement.setMovementType(InventoryMovement.PURCHASE);
            movement.setUnitCost(item.getUnitCost());
            movement.setReferenceId(order.getId());
            movement.setPerformedBy(getCurrentUserEmail());

            inventoryMovementRepository.save(movement);
        }

        boolean fullyReceived = order.getItems().stream()
                .allMatch(item ->
                        item.getQuantityReceived()
                                .equals(item.getQuantityOrdered())
                );

        boolean partiallyReceived = order.getItems().stream()
                .anyMatch(item -> item.getQuantityReceived() > 0);

        if (fullyReceived) {
            order.setStatus("RECEIVED");
            order.setReceivedAt(LocalDateTime.now());
        } else if (partiallyReceived) {
            order.setStatus("PARTIALLY_RECEIVED");
        }

        PurchaseOrder saved = purchaseOrderRepository.save(order);

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "RECEIVE",
                "PURCHASE",
                saved.getId(),
                "Received items for purchase order #" + saved.getId()
        );

        notificationService.create(
                "Purchase Stock Received",
                "Stock has been received for purchase order #"
                        + saved.getId() + ".",
                "PURCHASE",
                saved.getId()
        );

        return getPurchaseById(saved.getId());
    }

    @Transactional
    public PurchaseOrder cancelPurchase(Long id) {
        PurchaseOrder order = lockPurchase(id);

        if ("RECEIVED".equals(order.getStatus())
                || "CANCELLED".equals(order.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This purchase order cannot be cancelled"
            );
        }

        order.setStatus("CANCELLED");

        PurchaseOrder saved = purchaseOrderRepository.save(order);

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "CANCEL",
                "PURCHASE",
                saved.getId(),
                "Cancelled purchase order #" + saved.getId()
        );

        notificationService.create(
                "Purchase Order Cancelled",
                "Purchase order #" + saved.getId() + " has been cancelled.",
                "PURCHASE",
                saved.getId()
        );

        return saved;
    }

    // Lock before loading, so two requests cannot receive the same items.
    private PurchaseOrder lockPurchase(Long id) {
        purchaseOrderRepository.findByIdForUpdate(id);
        return getPurchaseById(id);
    }

    private String clean(String value) {
        return value == null || value.isBlank()
                ? null
                : value.trim();
    }
}
