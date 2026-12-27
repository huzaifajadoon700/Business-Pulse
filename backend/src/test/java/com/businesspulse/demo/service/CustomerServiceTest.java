
package com.businesspulse.demo.service;

import com.businesspulse.demo.repository.SalesOrderRepository;
import com.businesspulse.demo.entity.Customer;
import com.businesspulse.demo.exception.ResourceNotFoundException;
import com.businesspulse.demo.repository.CustomerRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.InOrder;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private ActivityLogService activityLogService;

    @Mock
    private SalesOrderRepository salesOrderRepository;

    @InjectMocks
    private CustomerService customerService;

    private Customer customer;

    @BeforeEach
    void setUp() {

        customer = new Customer();
        customer.setId(1L);
        customer.setName("Ali Khan");
        customer.setEmail("ali@example.com");
        customer.setPhone("03001234567");
        customer.setCompany("ABC Technologies");
        customer.setAddress("Islamabad");
        customer.setCreatedAt(LocalDate.of(2025, 1, 10));
    }

    @AfterEach
    void cleanUp() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getAllCustomersShouldReturnAllCustomers() {

        when(customerRepository.findAll())
                .thenReturn(List.of(customer));

        List<Customer> result = customerService.getAllCustomers();

        assertEquals(1, result.size());
        assertEquals("Ali Khan", result.get(0).getName());

        verify(customerRepository).findAll();
    }

    @Test
    void getCustomerByIdShouldReturnCustomer() {

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        Customer result = customerService.getCustomerById(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("Ali Khan", result.getName());

        verify(customerRepository).findById(1L);
    }

    @Test
    void getCustomerByIdShouldThrowExceptionWhenNotFound() {

        when(customerRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> customerService.getCustomerById(99L)
        );

        verify(customerRepository).findById(99L);
    }

    @Test
    void createCustomerShouldSaveCustomerAndLogActivity() {

        when(customerRepository.existsByEmailIgnoreCase("ali@example.com"))
                .thenReturn(false);

        when(customerRepository.save(customer))
                .thenReturn(customer);

        Customer result = customerService.createCustomer(customer);

        assertNotNull(result);
        assertEquals("Ali Khan", result.getName());
        assertEquals("ali@example.com", result.getEmail());

        verify(customerRepository).save(customer);

        verify(activityLogService).logActivity(
                "SYSTEM",
                "CREATE",
                "CUSTOMER",
                1L,
                "Created customer: Ali Khan"
        );
    }

    @Test
    void createCustomerShouldRejectDuplicateEmail() {

        when(customerRepository.existsByEmailIgnoreCase("ali@example.com"))
                .thenReturn(true);

        assertThrows(
                ResponseStatusException.class,
                () -> customerService.createCustomer(customer)
        );

        verify(customerRepository, never()).save(any(Customer.class));
        verifyNoInteractions(activityLogService);
    }

    @Test
    void updateCustomerShouldUpdateCustomerAndLogActivity() {

        Customer updatedCustomer = new Customer();
        updatedCustomer.setName("Ahmed Khan");
        updatedCustomer.setEmail("ahmed@example.com");
        updatedCustomer.setPhone("03111234567");
        updatedCustomer.setCompany("XYZ Solutions");
        updatedCustomer.setAddress("Lahore");

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(customerRepository.existsByEmailIgnoreCase("ahmed@example.com"))
                .thenReturn(false);

        when(customerRepository.save(customer))
                .thenReturn(customer);

        Customer result = customerService.updateCustomer(1L, updatedCustomer);

        assertEquals("Ahmed Khan", result.getName());
        assertEquals("ahmed@example.com", result.getEmail());
        assertEquals("03111234567", result.getPhone());
        assertEquals("XYZ Solutions", result.getCompany());
        assertEquals("Lahore", result.getAddress());

        verify(customerRepository).save(customer);

        verify(activityLogService).logActivity(
                "SYSTEM",
                "UPDATE",
                "CUSTOMER",
                1L,
                "Updated customer: Ahmed Khan"
        );
    }

    @Test
    void updateCustomerShouldRejectDuplicateEmail() {

        Customer updatedCustomer = new Customer();
        updatedCustomer.setName("Ahmed Khan");
        updatedCustomer.setEmail("existing@example.com");

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(customerRepository.existsByEmailIgnoreCase("existing@example.com"))
                .thenReturn(true);

        assertThrows(
                ResponseStatusException.class,
                () -> customerService.updateCustomer(1L, updatedCustomer)
        );

        verify(customerRepository, never()).save(any(Customer.class));
        verifyNoInteractions(activityLogService);
    }

    @Test
    void updateCustomerShouldAllowKeepingSameEmail() {

        Customer updatedCustomer = new Customer();
        updatedCustomer.setName("Ahmed Khan");
        updatedCustomer.setEmail("ALI@example.com");
        updatedCustomer.setPhone("03111234567");
        updatedCustomer.setCompany("XYZ Solutions");
        updatedCustomer.setAddress("Lahore");

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(customerRepository.existsByEmailIgnoreCase("ALI@example.com"))
                .thenReturn(true);

        when(customerRepository.save(customer))
                .thenReturn(customer);

        Customer result = customerService.updateCustomer(1L, updatedCustomer);

        assertEquals("Ahmed Khan", result.getName());
        assertEquals("ALI@example.com", result.getEmail());

        verify(customerRepository).save(customer);
    }

    @Test
    void deleteCustomerShouldDeleteCustomerAndLogActivity() {

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        customerService.deleteCustomer(1L);

        InOrder inOrder = inOrder(activityLogService, customerRepository);

        inOrder.verify(customerRepository).delete(customer);

        inOrder.verify(activityLogService).logActivity(
                "SYSTEM",
                "DELETE",
                "CUSTOMER",
                1L,
                "Deleted customer: Ali Khan"
        );
    }

    @Test
    void deleteCustomerShouldThrowExceptionWhenNotFound() {

        when(customerRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> customerService.deleteCustomer(99L)
        );

        verify(customerRepository, never()).delete(any(Customer.class));
        verifyNoInteractions(activityLogService);
    }

    @Test
    void deleteCustomerShouldRefuseWhenCustomerHasOrders() {

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));
        when(salesOrderRepository.existsByCustomerId(1L))
                .thenReturn(true);

        assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> customerService.deleteCustomer(1L)
        );

        verify(customerRepository, never()).delete(customer);
        verifyNoInteractions(activityLogService);
    }
}
