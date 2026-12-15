
package com.businesspulse.demo.controller;

import com.businesspulse.demo.dto.InventoryAdjustmentRequest;
import com.businesspulse.demo.entity.InventoryMovement;
import com.businesspulse.demo.service.InventoryService;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
@Tag(
        name = "Inventory",
        description = "Inventory adjustment and stock history APIs"
)
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @PostMapping("/adjustments")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Adjust product stock")
    public InventoryMovement adjustStock(
            @Valid @RequestBody InventoryAdjustmentRequest request) {

        return inventoryService.adjustStock(request);
    }

    @GetMapping("/products/{productId}/history")
    @Operation(summary = "Get stock history for a product")
    public List<InventoryMovement> getProductHistory(
            @PathVariable Long productId) {

        return inventoryService.getProductHistory(productId);
    }

    @GetMapping("/history")
    @Operation(summary = "Get all inventory movements")
    public List<InventoryMovement> getAllHistory() {
        return inventoryService.getAllHistory();
    }
}
