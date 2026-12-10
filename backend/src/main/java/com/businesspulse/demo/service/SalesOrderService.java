
package com.businesspulse.demo.service;

import com.businesspulse.demo.entity.Customer;
import com.businesspulse.demo.entity.SalesOrder;
import com.businesspulse.demo.exception.ResourceNotFoundException;
import com.businesspulse.demo.repository.CustomerRepository;
import com.businesspulse.demo.repository.SalesOrderRepository;

import org.springframework.stereotype.Service;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

@Service
public class SalesOrderService {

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

    // Get authenticated user's email
    private String getCurrentUserEmail() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null && authentication.isAuthenticated()) {
            return authentication.getName();
        }

        return "SYSTEM";
    }

    // Get all orders
    public List<SalesOrder> getAllOrders() {
        return salesOrderRepository.findAll();
    }

    // Get order by ID
    public SalesOrder getOrderById(Long id) {
        return salesOrderRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found with ID: " + id));
    }

    // Get orders by customer
    public List<SalesOrder> getOrdersByCustomer(Long customerId) {

        if (!customerRepository.existsById(customerId)) {
            throw new ResourceNotFoundException(
                    "Customer not found with ID: " + customerId);
        }

        return salesOrderRepository.findByCustomerId(customerId);
    }

    // Create order
    public SalesOrder createOrder(SalesOrder order) {

        Long customerId = order.getCustomer().getId();

        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Customer not found with ID: " + customerId));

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

        SalesOrder existingOrder = getOrderById(id);

        Long customerId = updatedOrder.getCustomer().getId();

        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Customer not found with ID: " + customerId));

        existingOrder.setCustomer(customer);
        existingOrder.setOrderDate(updatedOrder.getOrderDate());
        existingOrder.setTotalAmount(updatedOrder.getTotalAmount());
        existingOrder.setStatus(updatedOrder.getStatus());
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
