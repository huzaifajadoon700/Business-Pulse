
package com.businesspulse.demo.service;

import com.businesspulse.demo.entity.Customer;
import com.businesspulse.demo.entity.SalesOrder;
import com.businesspulse.demo.exception.ResourceNotFoundException;
import com.businesspulse.demo.repository.CustomerRepository;
import com.businesspulse.demo.repository.SalesOrderRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class SalesOrderService {

    private static final Set<String> ALLOWED_STATUSES = Set.of(
            "Pending",
            "Processing",
            "Completed",
            "Cancelled"
    );

    private final SalesOrderRepository salesOrderRepository;
    private final CustomerRepository customerRepository;
    private final ActivityLogService activityLogService;

    public SalesOrderService(
            SalesOrderRepository salesOrderRepository,
            CustomerRepository customerRepository,
            ActivityLogService activityLogService) {

        this.salesOrderRepository = salesOrderRepository;
        this.customerRepository = customerRepository;
        this.activityLogService = activityLogService;
    }

    private String getCurrentUserEmail() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null && authentication.isAuthenticated()) {
            return authentication.getName();
        }

        return "SYSTEM";
    }

    // Validate customer information
    private Customer getCustomer(Long customerId) {

        if (customerId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Customer ID is required"
            );
        }

        return customerRepository.findById(customerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Customer not found with ID: " + customerId
                        ));
    }

    // Validate order amount
    private void validateAmount(BigDecimal amount) {

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Order amount must be greater than zero"
            );
        }
    }

    // Validate and normalize order status
    private String validateStatus(String status) {

        if (status == null || status.isBlank()) {
            return "Pending";
        }

        String normalized = status.trim();

        for (String allowedStatus : ALLOWED_STATUSES) {
            if (allowedStatus.equalsIgnoreCase(normalized)) {
                return allowedStatus;
            }
        }

        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid order status. Allowed statuses: Pending, Processing, Completed, Cancelled"
        );
    }

    // Get all orders
    @Transactional(readOnly = true)
    public List<SalesOrder> getAllOrders() {
        return salesOrderRepository.findAll();
    }

    // Get order by ID
    @Transactional(readOnly = true)
    public SalesOrder getOrderById(Long id) {

        return salesOrderRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found with ID: " + id
                        ));
    }

    // Get orders by customer
    @Transactional(readOnly = true)
    public List<SalesOrder> getOrdersByCustomer(Long customerId) {

        if (customerId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Customer ID is required"
            );
        }

        if (!customerRepository.existsById(customerId)) {
            throw new ResourceNotFoundException(
                    "Customer not found with ID: " + customerId
            );
        }

        return salesOrderRepository.findByCustomerId(customerId);
    }

    // Create order
    public SalesOrder createOrder(SalesOrder order) {

        if (order == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Order data is required"
            );
        }

        if (order.getCustomer() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Customer information is required"
            );
        }

        Long customerId = order.getCustomer().getId();

        Customer customer = getCustomer(customerId);

        validateAmount(order.getTotalAmount());

        order.setStatus(validateStatus(order.getStatus()));
        order.setCustomer(customer);

        SalesOrder savedOrder = salesOrderRepository.save(order);

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "CREATE",
                "ORDER",
                savedOrder.getId(),
                "Created order #" + savedOrder.getId()
                        + " for customer: " + customer.getName()
        );

        return savedOrder;
    }

    // Update order
    public SalesOrder updateOrder(Long id, SalesOrder updatedOrder) {

        if (updatedOrder == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Order data is required"
            );
        }

        if (updatedOrder.getCustomer() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Customer information is required"
            );
        }

        SalesOrder existingOrder = getOrderById(id);

        Long customerId = updatedOrder.getCustomer().getId();

        Customer customer = getCustomer(customerId);

        validateAmount(updatedOrder.getTotalAmount());

        existingOrder.setCustomer(customer);
        existingOrder.setOrderDate(updatedOrder.getOrderDate());
        existingOrder.setTotalAmount(updatedOrder.getTotalAmount());
        existingOrder.setStatus(validateStatus(updatedOrder.getStatus()));
        existingOrder.setNotes(updatedOrder.getNotes());

        SalesOrder savedOrder = salesOrderRepository.save(existingOrder);

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "UPDATE",
                "ORDER",
                savedOrder.getId(),
                "Updated order #" + savedOrder.getId()
                        + " for customer: " + customer.getName()
        );

        return savedOrder;
    }

    // Delete order
    public void deleteOrder(Long id) {

        SalesOrder order = getOrderById(id);

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "DELETE",
                "ORDER",
                order.getId(),
                "Deleted order #" + order.getId()
        );

        salesOrderRepository.delete(order);
    }
}
