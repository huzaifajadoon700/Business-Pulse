
package com.businesspulse.demo.controller;

import com.businesspulse.demo.entity.SalesOrder;
import com.businesspulse.demo.service.SalesOrderService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@CrossOrigin(origins = "http://localhost:5173")
public class SalesOrderController {

    private final SalesOrderService salesOrderService;

    public SalesOrderController(SalesOrderService salesOrderService) {
        this.salesOrderService = salesOrderService;
    }

    // Get all orders
    @GetMapping
    public ResponseEntity<List<SalesOrder>> getAllOrders() {
        return ResponseEntity.ok(salesOrderService.getAllOrders());
    }

    // Get order by ID
    @GetMapping("/{id}")
    public ResponseEntity<SalesOrder> getOrderById(@PathVariable Long id) {
        return ResponseEntity.ok(salesOrderService.getOrderById(id));
    }

    // Get orders by customer
    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<SalesOrder>> getOrdersByCustomer(
            @PathVariable Long customerId) {
        return ResponseEntity.ok(
                salesOrderService.getOrdersByCustomer(customerId)
        );
    }

    // Create order
    @PostMapping
    public ResponseEntity<SalesOrder> createOrder(
            @Valid @RequestBody SalesOrder order) {

        SalesOrder savedOrder = salesOrderService.createOrder(order);

        return ResponseEntity.status(HttpStatus.CREATED).body(savedOrder);
    }

    // Update order
    @PutMapping("/{id}")
    public ResponseEntity<SalesOrder> updateOrder(
            @PathVariable Long id,
            @Valid @RequestBody SalesOrder order) {

        return ResponseEntity.ok(
                salesOrderService.updateOrder(id, order)
        );
    }

    // Delete order
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteOrder(@PathVariable Long id) {

        salesOrderService.deleteOrder(id);

        return ResponseEntity.noContent().build();
    }
}
