
package com.businesspulse.demo.controller;

import com.businesspulse.demo.entity.SalesOrder;
import com.businesspulse.demo.service.SalesOrderService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@CrossOrigin(origins = "http://localhost:5173")
@Tag(name = "Order Management", description = "APIs for managing customer sales orders.")
public class SalesOrderController {

    private final SalesOrderService salesOrderService;

    public SalesOrderController(SalesOrderService salesOrderService) {
        this.salesOrderService = salesOrderService;
    }

    @GetMapping
    @Operation(summary = "Get all orders", description = "Retrieves all sales orders.")
    @ApiResponse(responseCode = "200", description = "Orders retrieved successfully")
    public ResponseEntity<List<SalesOrder>> getAllOrders() {
        return ResponseEntity.ok(salesOrderService.getAllOrders());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get order by ID", description = "Retrieves a specific sales order.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Order retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Order not found")
    })
    public ResponseEntity<SalesOrder> getOrderById(
            @Parameter(description = "Order ID", example = "1")
            @PathVariable Long id) {
        return ResponseEntity.ok(salesOrderService.getOrderById(id));
    }

    @GetMapping("/customer/{customerId}")
    @Operation(summary = "Get orders by customer", description = "Retrieves all orders belonging to a customer.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Customer orders retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Customer not found")
    })
    public ResponseEntity<List<SalesOrder>> getOrdersByCustomer(
            @Parameter(description = "Customer ID", example = "1")
            @PathVariable Long customerId) {
        return ResponseEntity.ok(salesOrderService.getOrdersByCustomer(customerId));
    }

    @PostMapping
    @Operation(summary = "Create order", description = "Creates a new sales order for a customer.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Order created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid order data"),
            @ApiResponse(responseCode = "404", description = "Customer not found")
    })
    public ResponseEntity<SalesOrder> createOrder(
            @Valid @RequestBody SalesOrder order) {

        SalesOrder savedOrder = salesOrderService.createOrder(order);

        return ResponseEntity.status(HttpStatus.CREATED).body(savedOrder);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update order", description = "Updates an existing sales order.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Order updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid order data"),
            @ApiResponse(responseCode = "404", description = "Order or customer not found")
    })
    public ResponseEntity<SalesOrder> updateOrder(
            @Parameter(description = "Order ID", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody SalesOrder order) {

        return ResponseEntity.ok(salesOrderService.updateOrder(id, order));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete order", description = "Deletes a sales order.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Order deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Order not found")
    })
    public ResponseEntity<Void> deleteOrder(
            @Parameter(description = "Order ID", example = "1")
            @PathVariable Long id) {

        salesOrderService.deleteOrder(id);

        return ResponseEntity.noContent().build();
    }
}
