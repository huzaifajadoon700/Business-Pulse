package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.InventoryAdjustmentRequest;
import com.businesspulse.demo.dto.ProductCostRequest;
import com.businesspulse.demo.dto.ReorderSettingsRequest;
import com.businesspulse.demo.entity.InventoryMovement;
import com.businesspulse.demo.entity.Product;
import com.businesspulse.demo.repository.InventoryMovementRepository;
import com.businesspulse.demo.repository.ProductRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private InventoryMovementRepository movementRepository;

    @Mock
    private ActivityLogService activityLogService;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private InventoryService inventoryService;

    private Product product;

    @BeforeEach
    void createProduct() {
        product = new Product();
        product.setId(1L);
        product.setName("Mouse");
        product.setSku("M-1");
        product.setPrice(new BigDecimal("500.00"));
        product.setStockQuantity(10);
        product.setAverageCost(new BigDecimal("100.0000"));

        lenient().when(productRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(product));
        lenient().when(movementRepository.save(any(InventoryMovement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private InventoryMovement adjust(
            int change, String category, String unitCost) {
        return inventoryService.adjustStock(new InventoryAdjustmentRequest(
                1L, change, "Monthly count", category,
                unitCost == null ? null : new BigDecimal(unitCost)));
    }

    private void assertRejected(
            HttpStatus status, org.junit.jupiter.api.function.Executable call) {
        assertEquals(status, assertThrows(
                ResponseStatusException.class, call).getStatusCode());
        assertEquals(10, product.getStockQuantity());
        verify(movementRepository, never()).save(any());
    }

    @Test
    void stockInWithCostChangesTheAverage() {
        adjust(10, null, "200.00");

        assertEquals(20, product.getStockQuantity());
        assertEquals(new BigDecimal("150.0000"), product.getAverageCost());
    }

    @Test
    void stockInWithoutCostKeepsTheAverage() {
        InventoryMovement movement = adjust(5, "RETURNED", null);

        assertEquals(new BigDecimal("100.0000"), product.getAverageCost());
        assertEquals(new BigDecimal("100.0000"), movement.getUnitCost());
    }

    @Test
    void stockOutRecordsCategoryAndCostAndKeepsTheAverage() {
        InventoryMovement movement = adjust(-3, "damaged", null);

        assertEquals(7, product.getStockQuantity());
        assertEquals(new BigDecimal("100.0000"), product.getAverageCost());
        assertEquals(InventoryMovement.ADJUSTMENT, movement.getMovementType());
        assertEquals("DAMAGED", movement.getAdjustmentCategory());
        assertEquals(new BigDecimal("100.0000"), movement.getUnitCost());
        assertEquals("SYSTEM", movement.getPerformedBy());
    }

    @Test
    void missingCategoryIsSavedAsOther() {
        assertEquals("OTHER", adjust(1, " ", null).getAdjustmentCategory());
    }

    @Test
    void invalidAdjustmentsAreRejected() {
        assertRejected(HttpStatus.BAD_REQUEST, () -> adjust(-11, null, null));
        assertRejected(HttpStatus.BAD_REQUEST, () -> adjust(0, null, null));
        assertRejected(HttpStatus.BAD_REQUEST, () -> adjust(1, "STOLEN?", null));
        assertRejected(HttpStatus.BAD_REQUEST, () -> adjust(-1, null, "50.00"));
    }

    @Test
    void costCorrectionDoesNotChangeStock() {
        inventoryService.updateCost(1L, new ProductCostRequest(
                new BigDecimal("80.00"), "Wrong price entered"));

        assertEquals(new BigDecimal("80.0000"), product.getAverageCost());
        assertEquals(10, product.getStockQuantity());
        verify(activityLogService).logActivity(
                eq("SYSTEM"), eq("UPDATE_COST"), eq("INVENTORY"), eq(1L), any());
    }

    @Test
    void reorderSettingsAreSaved() {
        inventoryService.updateReorderSettings(
                1L, new ReorderSettingsRequest(8, 40));

        assertEquals(8, product.getLowStockThreshold());
        assertEquals(40, product.getReorderQuantity());
    }

    @Test
    void unknownProductIsNotFound() {
        when(productRepository.findByIdForUpdate(9L))
                .thenReturn(Optional.empty());

        assertRejected(HttpStatus.NOT_FOUND, () ->
                inventoryService.updateReorderSettings(
                        9L, new ReorderSettingsRequest(8, null)));
    }

    @Test
    void averageCostRules() {
        BigDecimal cost = new BigDecimal("100");
        BigDecimal added = new BigDecimal("130.00");

        // Unknown cost or empty stock: use the new cost
        assertEquals(new BigDecimal("130.0000"),
                InventoryCosting.averageAfterStockIn(null, 5, 1, added));
        assertEquals(new BigDecimal("130.0000"),
                InventoryCosting.averageAfterStockIn(cost, 0, 1, added));
        // (2 x 100 + 1 x 130) / 3
        assertEquals(new BigDecimal("110.0000"),
                InventoryCosting.averageAfterStockIn(cost, 2, 1, added));
        assertEquals(cost,
                InventoryCosting.averageAfterStockIn(cost, 2, 1, null));
        assertNull(InventoryCosting.value(null, 4));
        assertEquals(new BigDecimal("33.33"),
                InventoryCosting.value(new BigDecimal("11.1111"), 3));
    }
}
