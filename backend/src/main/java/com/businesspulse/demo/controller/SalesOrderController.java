
package com.businesspulse.demo.controller;

import com.businesspulse.demo.dto.SalesOrderRequest;
import com.businesspulse.demo.entity.SalesOrder;
import com.businesspulse.demo.service.SalesOrderService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@CrossOrigin(origins = "http://localhost:5173")
@Tag(name = "Order Management",
        description = "APIs for managing customer sales orders.")
public class SalesOrderController {

    private final SalesOrderService salesOrderService;

    public SalesOrderController(SalesOrderService salesOrderService) {
        this.salesOrderService = salesOrderService;
    }

    @GetMapping
    @Operation(summary = "Get all orders")
    public ResponseEntity<List<SalesOrder>> getAllOrders() {
        return ResponseEntity.ok(salesOrderService.getAllOrders());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get order by ID")
    public ResponseEntity<SalesOrder> getOrderById(
            @PathVariable Long id) {
        return ResponseEntity.ok(salesOrderService.getOrderById(id));
    }

    @GetMapping("/customer/{customerId}")
    @Operation(summary = "Get orders by customer")
    public ResponseEntity<List<SalesOrder>> getOrdersByCustomer(
            @PathVariable Long customerId) {
        return ResponseEntity.ok(
                salesOrderService.getOrdersByCustomer(customerId));
    }

    @PostMapping
    @Operation(summary = "Create a multi-product order")
    public ResponseEntity<SalesOrder> createOrder(
            @Valid @RequestBody SalesOrderRequest request) {

        SalesOrder saved = salesOrderService.createOrder(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update order or change its status")
    public ResponseEntity<SalesOrder> updateOrder(
            @PathVariable Long id,
            @Valid @RequestBody SalesOrderRequest request) {

        return ResponseEntity.ok(
                salesOrderService.updateOrder(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an order")
    public ResponseEntity<Void> deleteOrder(@PathVariable Long id) {
        salesOrderService.deleteOrder(id);
        return ResponseEntity.noContent().build();
    }
}
