
package com.businesspulse.demo.service;

import com.businesspulse.demo.entity.Customer;
import com.businesspulse.demo.entity.SalesOrder;
import com.businesspulse.demo.exception.ResourceNotFoundException;
import com.businesspulse.demo.repository.CustomerRepository;
import com.businesspulse.demo.repository.SalesOrderRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SalesOrderServiceTest {

    @Mock
    private SalesOrderRepository salesOrderRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private ActivityLogService activityLogService;

    @InjectMocks
    private SalesOrderService salesOrderService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private Customer createCustomer() {
        Customer customer = new Customer();
        customer.setId(1L);
        customer.setName("Test Customer");
        customer.setEmail("customer@example.com");
        return customer;
    }

    private SalesOrder createOrder(Customer customer) {
        SalesOrder order = new SalesOrder();
        order.setId(1L);
        order.setCustomer(customer);
        order.setOrderDate(LocalDate.of(2026, 12, 14));
        order.setTotalAmount(new BigDecimal("1500.00"));
        order.setStatus("Pending");
        order.setNotes("Test order");
        return order;
    }

    // GET ALL ORDERS

    @Test
    void getAllOrders_shouldReturnAllOrders() {
        Customer customer = createCustomer();
        List<SalesOrder> orders = List.of(createOrder(customer));

        when(salesOrderRepository.findAll()).thenReturn(orders);

        List<SalesOrder> result = salesOrderService.getAllOrders();

        assertEquals(1, result.size());
        assertEquals("Pending", result.get(0).getStatus());

        verify(salesOrderRepository).findAll();
    }

    // GET ORDER BY ID

    @Test
    void getOrderById_shouldReturnOrderWhenFound() {
        Customer customer = createCustomer();
        SalesOrder order = createOrder(customer);

        when(salesOrderRepository.findById(1L))
                .thenReturn(Optional.of(order));

        SalesOrder result = salesOrderService.getOrderById(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());

        verify(salesOrderRepository).findById(1L);
    }

    @Test
    void getOrderById_shouldThrowExceptionWhenNotFound() {
        when(salesOrderRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> salesOrderService.getOrderById(99L)
        );
    }

    // GET ORDERS BY CUSTOMER

    @Test
    void getOrdersByCustomer_shouldReturnCustomerOrders() {
        Customer customer = createCustomer();
        List<SalesOrder> orders = List.of(createOrder(customer));

        when(customerRepository.existsById(1L)).thenReturn(true);
        when(salesOrderRepository.findByCustomerId(1L))
                .thenReturn(orders);

        List<SalesOrder> result =
                salesOrderService.getOrdersByCustomer(1L);

        assertEquals(1, result.size());

        verify(customerRepository).existsById(1L);
        verify(salesOrderRepository).findByCustomerId(1L);
    }

    @Test
    void getOrdersByCustomer_shouldRejectNullCustomerId() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> salesOrderService.getOrdersByCustomer(null)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void getOrdersByCustomer_shouldThrowWhenCustomerDoesNotExist() {
        when(customerRepository.existsById(99L)).thenReturn(false);

        assertThrows(
                ResourceNotFoundException.class,
                () -> salesOrderService.getOrdersByCustomer(99L)
        );

        verify(salesOrderRepository, never()).findByCustomerId(anyLong());
    }

    // CREATE ORDER

    @Test
    void createOrder_shouldSaveOrderAndLogActivity() {
        Customer customer = createCustomer();
        SalesOrder order = createOrder(customer);

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(salesOrderRepository.save(any(SalesOrder.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        SalesOrder result = salesOrderService.createOrder(order);

        assertNotNull(result);
        assertEquals(customer, result.getCustomer());
        assertEquals("Pending", result.getStatus());
        assertEquals(new BigDecimal("1500.00"), result.getTotalAmount());

        verify(salesOrderRepository).save(order);
        verify(activityLogService).logActivity(
                "SYSTEM",
                "CREATE",
                "ORDER",
                1L,
                "Created order #1 for customer: Test Customer"
        );
    }

    @Test
    void createOrder_shouldRejectNullOrder() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> salesOrderService.createOrder(null)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(salesOrderRepository, never()).save(any());
    }

    @Test
    void createOrder_shouldRejectMissingCustomerInformation() {
        SalesOrder order = createOrder(null);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> salesOrderService.createOrder(order)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void createOrder_shouldRejectNullCustomerId() {
        Customer customer = createCustomer();
        customer.setId(null);

        SalesOrder order = createOrder(customer);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> salesOrderService.createOrder(order)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void createOrder_shouldThrowWhenCustomerDoesNotExist() {
        Customer customer = createCustomer();
        SalesOrder order = createOrder(customer);

        when(customerRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> salesOrderService.createOrder(order)
        );

        verify(salesOrderRepository, never()).save(any());
    }

    @Test
    void createOrder_shouldRejectZeroAmount() {
        Customer customer = createCustomer();
        SalesOrder order = createOrder(customer);
        order.setTotalAmount(BigDecimal.ZERO);

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> salesOrderService.createOrder(order)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void createOrder_shouldRejectNullAmount() {
        Customer customer = createCustomer();
        SalesOrder order = createOrder(customer);
        order.setTotalAmount(null);

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        assertThrows(
                ResponseStatusException.class,
                () -> salesOrderService.createOrder(order)
        );
    }

    @Test
    void createOrder_shouldRejectNegativeAmount() {
        Customer customer = createCustomer();
        SalesOrder order = createOrder(customer);
        order.setTotalAmount(new BigDecimal("-100.00"));

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        assertThrows(
                ResponseStatusException.class,
                () -> salesOrderService.createOrder(order)
        );
    }

    @Test
    void createOrder_shouldDefaultBlankStatusToPending() {
        Customer customer = createCustomer();
        SalesOrder order = createOrder(customer);
        order.setStatus(" ");

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(salesOrderRepository.save(any(SalesOrder.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        SalesOrder result = salesOrderService.createOrder(order);

        assertEquals("Pending", result.getStatus());
    }

    @Test
    void createOrder_shouldNormalizeStatus() {
        Customer customer = createCustomer();
        SalesOrder order = createOrder(customer);
        order.setStatus("  cOmPlEtEd  ");

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(salesOrderRepository.save(any(SalesOrder.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        SalesOrder result = salesOrderService.createOrder(order);

        assertEquals("Completed", result.getStatus());
    }

    @Test
    void createOrder_shouldRejectInvalidStatus() {
        Customer customer = createCustomer();
        SalesOrder order = createOrder(customer);
        order.setStatus("Shipped");

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> salesOrderService.createOrder(order)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(salesOrderRepository, never()).save(any());
    }

    // UPDATE ORDER

    @Test
    void updateOrder_shouldUpdateOrderAndLogActivity() {
        Customer customer = createCustomer();
        SalesOrder existingOrder = createOrder(customer);

        SalesOrder updatedOrder = createOrder(customer);
        updatedOrder.setTotalAmount(new BigDecimal("2500.00"));
        updatedOrder.setStatus("Processing");
        updatedOrder.setNotes("Updated notes");

        when(salesOrderRepository.findById(1L))
                .thenReturn(Optional.of(existingOrder));

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        when(salesOrderRepository.save(any(SalesOrder.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        SalesOrder result =
                salesOrderService.updateOrder(1L, updatedOrder);

        assertEquals(new BigDecimal("2500.00"), result.getTotalAmount());
        assertEquals("Processing", result.getStatus());
        assertEquals("Updated notes", result.getNotes());

        verify(activityLogService).logActivity(
                "SYSTEM",
                "UPDATE",
                "ORDER",
                1L,
                "Updated order #1 for customer: Test Customer"
        );
    }

    @Test
    void updateOrder_shouldRejectNullOrder() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> salesOrderService.updateOrder(1L, null)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void updateOrder_shouldRejectMissingCustomerInformation() {
        SalesOrder updatedOrder = createOrder(null);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> salesOrderService.updateOrder(1L, updatedOrder)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void updateOrder_shouldThrowWhenOrderDoesNotExist() {
        Customer customer = createCustomer();
        SalesOrder updatedOrder = createOrder(customer);

        when(salesOrderRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> salesOrderService.updateOrder(99L, updatedOrder)
        );
    }

    @Test
    void updateOrder_shouldRejectInvalidStatus() {
        Customer customer = createCustomer();
        SalesOrder existingOrder = createOrder(customer);
        SalesOrder updatedOrder = createOrder(customer);
        updatedOrder.setStatus("Shipped");

        when(salesOrderRepository.findById(1L))
                .thenReturn(Optional.of(existingOrder));

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> salesOrderService.updateOrder(1L, updatedOrder)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void updateOrder_shouldRejectInvalidAmount() {
        Customer customer = createCustomer();
        SalesOrder existingOrder = createOrder(customer);
        SalesOrder updatedOrder = createOrder(customer);
        updatedOrder.setTotalAmount(BigDecimal.ZERO);

        when(salesOrderRepository.findById(1L))
                .thenReturn(Optional.of(existingOrder));

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> salesOrderService.updateOrder(1L, updatedOrder)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    // DELETE ORDER

    @Test
    void deleteOrder_shouldDeleteOrderAndLogActivity() {
        Customer customer = createCustomer();
        SalesOrder order = createOrder(customer);

        when(salesOrderRepository.findById(1L))
                .thenReturn(Optional.of(order));

        salesOrderService.deleteOrder(1L);

        verify(activityLogService).logActivity(
                "SYSTEM",
                "DELETE",
                "ORDER",
                1L,
                "Deleted order #1"
        );

        verify(salesOrderRepository).delete(order);
    }

    @Test
    void deleteOrder_shouldThrowWhenOrderDoesNotExist() {
        when(salesOrderRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> salesOrderService.deleteOrder(99L)
        );

        verify(salesOrderRepository, never()).delete(any());
        verifyNoInteractions(activityLogService);
    }
}
