
package com.businesspulse.demo.controller;

import com.businesspulse.demo.dto.PurchaseOrderRequest;
import com.businesspulse.demo.dto.PurchaseReceiveRequest;
import com.businesspulse.demo.entity.PurchaseOrder;
import com.businesspulse.demo.service.PurchaseOrderService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/purchases")
public class PurchaseOrderController {

    private final PurchaseOrderService purchaseOrderService;

    public PurchaseOrderController(
            PurchaseOrderService purchaseOrderService
    ) {
        this.purchaseOrderService = purchaseOrderService;
    }

    @GetMapping
    public List<PurchaseOrder> getAllPurchases() {
        return purchaseOrderService.getAllPurchases();
    }

    @GetMapping("/{id}")
    public PurchaseOrder getPurchaseById(@PathVariable Long id) {
        return purchaseOrderService.getPurchaseById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseOrder createPurchaseOrder(
            @Valid @RequestBody PurchaseOrderRequest request
    ) {
        return purchaseOrderService.createPurchaseOrder(request);
    }

    @PostMapping("/{id}/receive")
    public PurchaseOrder receiveItems(
            @PathVariable Long id,
            @Valid @RequestBody PurchaseReceiveRequest request
    ) {
        return purchaseOrderService.receiveItems(id, request);
    }

    @PatchMapping("/{id}/cancel")
    public PurchaseOrder cancelPurchase(@PathVariable Long id) {
        return purchaseOrderService.cancelPurchase(id);
    }
}
