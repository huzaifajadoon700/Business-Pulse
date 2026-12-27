
package com.businesspulse.demo.service;

import com.businesspulse.demo.entity.Customer;
import com.businesspulse.demo.repository.CustomerRepository;
import com.businesspulse.demo.repository.SalesOrderRepository;
import com.businesspulse.demo.exception.ResourceNotFoundException;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final ActivityLogService activityLogService;

    private final SalesOrderRepository salesOrderRepository;

    public CustomerService(
            CustomerRepository customerRepository,
            ActivityLogService activityLogService,
            SalesOrderRepository salesOrderRepository) {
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

    // Get all customers
    public List<Customer> getAllCustomers() {
        return customerRepository.findAll();
    }

    // Get customer by ID
    public Customer getCustomerById(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Customer not found with ID: " + id));
    }

    // Create customer
    public Customer createCustomer(Customer customer) {

        if (customerRepository.existsByEmailIgnoreCase(customer.getEmail())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Customer email already exists"
            );
        }

        Customer savedCustomer = customerRepository.save(customer);

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "CREATE",
                "CUSTOMER",
                savedCustomer.getId(),
                "Created customer: " + savedCustomer.getName()
        );

        return savedCustomer;
    }

    // Update customer
    public Customer updateCustomer(Long id, Customer updatedCustomer) {

        Customer existingCustomer = getCustomerById(id);

        if (customerRepository.existsByEmailIgnoreCase(updatedCustomer.getEmail())
                && !existingCustomer.getEmail().equalsIgnoreCase(updatedCustomer.getEmail())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Customer email already exists"
            );
        }

        existingCustomer.setName(updatedCustomer.getName());
        existingCustomer.setEmail(updatedCustomer.getEmail());
        existingCustomer.setPhone(updatedCustomer.getPhone());
        existingCustomer.setCompany(updatedCustomer.getCompany());
        existingCustomer.setAddress(updatedCustomer.getAddress());

        Customer savedCustomer = customerRepository.save(existingCustomer);

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "UPDATE",
                "CUSTOMER",
                savedCustomer.getId(),
                "Updated customer: " + savedCustomer.getName()
        );

        return savedCustomer;
    }

    // Delete customer
    public void deleteCustomer(Long id) {

        Customer customer = getCustomerById(id);

        if (salesOrderRepository.existsByCustomerId(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This customer has orders and cannot be deleted"
            );
        }

        customerRepository.delete(customer);

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "DELETE",
                "CUSTOMER",
                customer.getId(),
                "Deleted customer: " + customer.getName()
        );
    }
}
