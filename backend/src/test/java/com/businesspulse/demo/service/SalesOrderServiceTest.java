
package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.OrderItemRequest;
import com.businesspulse.demo.dto.SalesOrderRequest;
import com.businesspulse.demo.entity.Customer;
import com.businesspulse.demo.entity.Invoice;
import com.businesspulse.demo.entity.OrderItem;
import com.businesspulse.demo.entity.Product;
import com.businesspulse.demo.entity.SalesOrder;
import com.businesspulse.demo.exception.ResourceNotFoundException;
import com.businesspulse.demo.repository.CustomerRepository;
import com.businesspulse.demo.repository.InventoryMovementRepository;
import com.businesspulse.demo.repository.InvoiceRepository;
import com.businesspulse.demo.repository.ProductRepository;
import com.businesspulse.demo.repository.SalesOrderRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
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
    private ProductRepository productRepository;

    @Mock
    private InventoryMovementRepository movementRepository;

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private NotificationService notificationService;

    @Mock
    private ActivityLogService activityLogService;

    @InjectMocks
    private SalesOrderService salesOrderService;

    private Product product;

    @BeforeEach
    void createProduct() {
        product = new Product();
        product.setId(1L);
        product.setName("Test Product");
        product.setSku("TEST-1");
        product.setPrice(new BigDecimal("500.00"));
        product.setStockQuantity(10);
        product.setActive(true);
    }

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
        ReflectionTestUtils.setField(order, "id", 1L);
        order.setCustomer(customer);
        order.setOrderDate(LocalDate.of(2026, 12, 14));
        order.setTotalAmount(new BigDecimal("1500.00"));
        order.setStatus("Pending");
        order.setNotes("Test order");
        return order;
    }

    private OrderItemRequest item(int quantity) {
        return new OrderItemRequest(1L, quantity);
    }

    private SalesOrderRequest request(
            String status, OrderItemRequest... items) {
        return new SalesOrderRequest(
                1L,
                LocalDate.of(2026, 12, 14),
                status,
                "Updated notes",
                List.of(items));
    }

    private void givenCustomerAndProduct() {
        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(createCustomer()));
        when(productRepository.findById(1L))
                .thenReturn(Optional.of(product));
    }

    // The database assigns the ID on save
    private void givenSaveReturnsOrder() {
        when(salesOrderRepository.save(any(SalesOrder.class)))
                .thenAnswer(invocation -> {
                    SalesOrder order = invocation.getArgument(0);
                    ReflectionTestUtils.setField(order, "id", 1L);
                    return order;
                });
    }

    private SalesOrder givenExistingOrder(String status) {
        SalesOrder order = createOrder(createCustomer());
        order.setStatus(status);
        when(salesOrderRepository.findById(1L))
                .thenReturn(Optional.of(order));
        return order;
    }

    private void givenCompletedOrder() {
        SalesOrder order = givenExistingOrder("Completed");

        OrderItem orderItem = new OrderItem();
        orderItem.setProduct(product);
        orderItem.setQuantity(4);
        order.addItem(orderItem);

        givenSaveReturnsOrder();
        when(productRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(product));
    }

    private Invoice givenCompletedOrderWithInvoice(String paidAmount) {
        givenCompletedOrder();

        Invoice invoice = new Invoice();
        invoice.setInvoiceNumber("INV-1");
        invoice.setGrandTotal(new BigDecimal("2000.00"));
        invoice.setPaidAmount(new BigDecimal(paidAmount));
        invoice.setBalance(
                invoice.getGrandTotal().subtract(invoice.getPaidAmount()));

        when(invoiceRepository.findBySalesOrderIdForUpdate(1L))
                .thenReturn(Optional.of(invoice));
        return invoice;
    }

    private void assertCreateRejected(SalesOrderRequest request) {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> salesOrderService.createOrder(request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(salesOrderRepository, never()).save(any());
    }

    private void assertUpdateRejected(
            HttpStatus status, SalesOrderRequest request) {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> salesOrderService.updateOrder(1L, request)
        );

        assertEquals(status, exception.getStatusCode());
        verify(salesOrderRepository, never()).save(any());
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
        givenCustomerAndProduct();
        givenSaveReturnsOrder();

        SalesOrder result = salesOrderService.createOrder(
                request("Pending", item(3)));

        assertEquals("Test Customer", result.getCustomer().getName());
        assertEquals("Pending", result.getStatus());
        assertEquals(new BigDecimal("1500.00"), result.getTotalAmount());
        assertEquals(1, result.getItems().size());

        verify(salesOrderRepository).save(result);
        verify(activityLogService).logActivity(
                "SYSTEM",
                "CREATE",
                "ORDER",
                1L,
                "Created order #1 for customer: Test Customer"
        );
    }

    @Test
    void createOrder_shouldThrowWhenCustomerDoesNotExist() {
        when(customerRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> salesOrderService.createOrder(request("Pending", item(1)))
        );

        verify(salesOrderRepository, never()).save(any());
    }

    @Test
    void createOrder_shouldAlwaysStartAsPending() {
        givenCustomerAndProduct();
        givenSaveReturnsOrder();

        SalesOrder result = salesOrderService.createOrder(
                request("Completed", item(1)));

        assertEquals("Pending", result.getStatus());
        assertEquals(10, product.getStockQuantity());
    }

    @Test
    void createOrder_shouldRejectOrderWithoutItems() {
        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(createCustomer()));

        assertCreateRejected(request("Pending"));
    }

    @Test
    void createOrder_shouldRejectDuplicateProducts() {
        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(createCustomer()));

        assertCreateRejected(request("Pending", item(1), item(2)));
    }

    @Test
    void createOrder_shouldRejectInvalidQuantity() {
        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(createCustomer()));

        assertCreateRejected(request("Pending", item(0)));
    }

    @Test
    void createOrder_shouldRejectInactiveProduct() {
        givenCustomerAndProduct();
        product.setActive(false);

        assertCreateRejected(request("Pending", item(1)));
    }

    @Test
    void createOrder_shouldRejectZeroTotal() {
        givenCustomerAndProduct();
        product.setPrice(BigDecimal.ZERO);

        assertCreateRejected(request("Pending", item(1)));
    }

    // UPDATE ORDER

    @Test
    void updateOrder_shouldUpdateOrderAndLogActivity() {
        givenExistingOrder("Pending");
        givenCustomerAndProduct();
        givenSaveReturnsOrder();

        SalesOrder result = salesOrderService.updateOrder(
                1L, request("  pRoCeSsInG ", item(5)));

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
    void updateOrder_shouldThrowWhenOrderDoesNotExist() {
        when(salesOrderRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> salesOrderService.updateOrder(
                        99L, request("Pending", item(1)))
        );
    }

    @Test
    void updateOrder_shouldRejectInvalidStatus() {
        givenExistingOrder("Pending");

        assertUpdateRejected(
                HttpStatus.BAD_REQUEST, request("Shipped", item(1)));
    }

    @Test
    void updateOrder_shouldDeductStockWhenCompleted() {
        givenExistingOrder("Pending");
        givenCustomerAndProduct();
        givenSaveReturnsOrder();
        when(productRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(product));

        SalesOrder result = salesOrderService.updateOrder(
                1L, request("Completed", item(4)));

        assertEquals("Completed", result.getStatus());
        assertEquals(6, product.getStockQuantity());
    }

    @Test
    void updateOrder_shouldRejectCompletionWithoutEnoughStock() {
        givenExistingOrder("Pending");
        givenCustomerAndProduct();
        when(productRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(product));

        assertUpdateRejected(
                HttpStatus.CONFLICT, request("Completed", item(11)));
        assertEquals(10, product.getStockQuantity());
    }

    @Test
    void updateOrder_shouldRejectChangesToCancelledOrder() {
        givenExistingOrder("Cancelled");

        assertUpdateRejected(
                HttpStatus.CONFLICT, request("Pending", item(1)));
    }

    @Test
    void updateOrder_shouldOnlyAllowCompletedOrderToBeCancelled() {
        givenExistingOrder("Completed");

        assertUpdateRejected(
                HttpStatus.CONFLICT, request("Pending", item(1)));
    }

    // CANCEL COMPLETED ORDER

    @Test
    void cancelCompletedOrder_shouldRestoreStockAndCancelUnpaidInvoice() {
        Invoice invoice = givenCompletedOrderWithInvoice("0.00");

        SalesOrder result = salesOrderService.updateOrder(
                1L, request("Cancelled", item(4)));

        assertEquals("Cancelled", result.getStatus());
        assertEquals(14, product.getStockQuantity());
        assertEquals("CANCELLED", invoice.getPaymentStatus());
        assertEquals(0, invoice.getBalance().signum());

        verify(invoiceRepository).save(invoice);
        verify(notificationService).create(
                eq("Invoice Cancelled"), anyString(), eq("INVOICE"), any());
    }

    @Test
    void completedOrder_shouldKeepCostAndReturnStockAtThatCost() {
        givenCustomerAndProduct();
        SalesOrder order = createOrder(createCustomer());
        product.setAverageCost(new BigDecimal("300.0000"));
        when(salesOrderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(productRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(product));
        givenSaveReturnsOrder();

        salesOrderService.updateOrder(1L, request("Completed", item(4)));

        assertEquals(new BigDecimal("300.0000"),
                order.getItems().get(0).getUnitCost());

        // Six units left, now bought at another price
        product.setAverageCost(new BigDecimal("350.0000"));
        salesOrderService.updateOrder(1L, request("Cancelled", item(4)));

        // (6 x 350 + 4 x 300) / 10
        assertEquals(new BigDecimal("330.0000"), product.getAverageCost());
        assertEquals(10, product.getStockQuantity());
    }

    @Test
    void cancelCompletedOrder_shouldKeepPaymentsAndFlagRefund() {
        Invoice invoice = givenCompletedOrderWithInvoice("500.00");

        salesOrderService.updateOrder(1L, request("Cancelled", item(4)));

        assertEquals("CANCELLED", invoice.getPaymentStatus());
        assertEquals(new BigDecimal("500.00"), invoice.getPaidAmount());
        assertEquals(0, invoice.getBalance().signum());

        verify(notificationService).create(
                eq("Invoice Cancelled - Refund Due"),
                contains("500.00"), eq("INVOICE"), any());
    }

    @Test
    void cancelCompletedOrder_shouldWorkWithoutInvoice() {
        givenCompletedOrder();
        when(invoiceRepository.findBySalesOrderIdForUpdate(1L))
                .thenReturn(Optional.empty());

        SalesOrder result = salesOrderService.updateOrder(
                1L, request("Cancelled", item(4)));

        assertEquals("Cancelled", result.getStatus());
        verify(invoiceRepository, never()).save(any());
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
