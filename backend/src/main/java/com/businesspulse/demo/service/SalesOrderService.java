
package com.businesspulse.demo.service;

import com.businesspulse.demo.entity.Customer;
import com.businesspulse.demo.entity.SalesOrder;
import com.businesspulse.demo.exception.ResourceNotFoundException;
import com.businesspulse.demo.repository.CustomerRepository;
import com.businesspulse.demo.repository.SalesOrderRepository;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SalesOrderService {

    private final SalesOrderRepository salesOrderRepository;
    private final CustomerRepository customerRepository;

    public SalesOrderService(
            SalesOrderRepository salesOrderRepository,
            CustomerRepository customerRepository) {
        this.salesOrderRepository = salesOrderRepository;
        this.customerRepository = customerRepository;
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

        return salesOrderRepository.save(order);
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

        return salesOrderRepository.save(existingOrder);
    }

    // Delete order
    public void deleteOrder(Long id) {

        SalesOrder order = getOrderById(id);

        salesOrderRepository.delete(order);
    }
}
