
package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.OrderItemRequest;
import com.businesspulse.demo.dto.SalesOrderRequest;
import com.businesspulse.demo.entity.*;
import com.businesspulse.demo.exception.ResourceNotFoundException;
import com.businesspulse.demo.repository.*;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.*;

@Service
@Transactional
public class SalesOrderService {

    private static final Set<String> ALLOWED_STATUSES =
            Set.of("Pending", "Processing", "Completed", "Cancelled");

    private final SalesOrderRepository salesOrderRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final InventoryMovementRepository movementRepository;
    private final ActivityLogService activityLogService;
    private final NotificationService notificationService;
    private final InvoiceRepository invoiceRepository;

    public SalesOrderService(
            SalesOrderRepository salesOrderRepository,
            CustomerRepository customerRepository,
            ProductRepository productRepository,
            InventoryMovementRepository movementRepository,
            ActivityLogService activityLogService,
            NotificationService notificationService,
            InvoiceRepository invoiceRepository) {

        this.salesOrderRepository = salesOrderRepository;
        this.customerRepository = customerRepository;
        this.productRepository = productRepository;
        this.movementRepository = movementRepository;
        this.activityLogService = activityLogService;
        this.notificationService = notificationService;
        this.invoiceRepository = invoiceRepository;
    }

    private String getCurrentUserEmail() {
        Authentication auth =
                SecurityContextHolder.getContext().getAuthentication();

        return auth != null && auth.isAuthenticated()
                ? auth.getName()
                : "SYSTEM";
    }

    @Transactional(readOnly = true)
    public List<SalesOrder> getAllOrders() {
        return salesOrderRepository.findAll();
    }

    @Transactional(readOnly = true)
    public SalesOrder getOrderById(Long id) {
        return salesOrderRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found with ID: " + id));
    }

    @Transactional(readOnly = true)
    public List<SalesOrder> getOrdersByCustomer(Long customerId) {
        if (!customerRepository.existsById(customerId)) {
            throw new ResourceNotFoundException(
                    "Customer not found with ID: " + customerId);
        }

        return salesOrderRepository.findByCustomerId(customerId);
    }

    public SalesOrder createOrder(SalesOrderRequest request) {

        Customer customer = customerRepository.findById(request.customerId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Customer not found with ID: " + request.customerId()));

        SalesOrder order = new SalesOrder();
        order.setCustomer(customer);

        order.setOrderDate(request.orderDate() != null
                ? request.orderDate()
                : java.time.LocalDate.now());

        order.setNotes(request.notes());

        // New orders always start as Pending.
        order.setStatus("Pending");

        replaceItems(order, request.items());
        calculateTotal(order);

        SalesOrder saved = salesOrderRepository.save(order);

        notificationService.create(
                "New Order Created",
                "Order #" + saved.getId() + " has been created.",
                "ORDER",
                saved.getId()
        );

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "CREATE",
                "ORDER",
                saved.getId(),
                "Created order #" + saved.getId()
                        + " for customer: " + customer.getName());

        return saved;
    }

    // Lock before loading, so one order cannot be completed or cancelled twice.
    private SalesOrder lockOrder(Long id) {
        salesOrderRepository.findByIdForUpdate(id);
        return getOrderById(id);
    }

    public SalesOrder updateOrder(Long id, SalesOrderRequest request) {

        SalesOrder order = lockOrder(id);

        String currentStatus = order.getStatus();
        String requestedStatus = normalizeStatus(request.status());

        if ("Cancelled".equalsIgnoreCase(currentStatus)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cancelled orders cannot be modified");
        }

        // A completed order can only be cancelled.
        if ("Completed".equalsIgnoreCase(currentStatus)) {

            if (!"Cancelled".equals(requestedStatus)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Completed orders can only be cancelled");
            }

            restoreStock(order);
            cancelInvoice(order);
            order.setStatus("Cancelled");
            order.setNotes(request.notes());

            SalesOrder saved = salesOrderRepository.save(order);

            notificationService.createOrderStatusNotification(
                    saved.getId(),
                    currentStatus,
                    "Cancelled"
            );

            activityLogService.logActivity(
                    getCurrentUserEmail(),
                    "UPDATE",
                    "ORDER",
                    saved.getId(),
                    "Cancelled completed order #" + saved.getId()
                            + " and restored product stock");

            return saved;
        }

        Customer customer = customerRepository.findById(request.customerId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Customer not found with ID: " + request.customerId()));

        order.setCustomer(customer);

        if (request.orderDate() != null) {
            order.setOrderDate(request.orderDate());
        }

        order.setNotes(request.notes());

        replaceItems(order, request.items());
        calculateTotal(order);

        if ("Completed".equals(requestedStatus)) {
            deductStock(order);
        }

        order.setStatus(requestedStatus);

        SalesOrder saved = salesOrderRepository.save(order);

        // Notify only when the status actually changes.
        if (currentStatus == null ||
                !currentStatus.equalsIgnoreCase(requestedStatus)) {

            notificationService.createOrderStatusNotification(
                    saved.getId(),
                    currentStatus,
                    requestedStatus
            );
        }

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "UPDATE",
                "ORDER",
                saved.getId(),
                "Updated order #" + saved.getId()
                        + " for customer: " + customer.getName());

        return saved;
    }

    private void replaceItems(
            SalesOrder order,
            List<OrderItemRequest> requests) {

        if (requests == null || requests.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "An order must contain at least one product");
        }

        Set<Long> productIds = new HashSet<>();

        for (OrderItemRequest request : requests) {
            if (!productIds.add(request.productId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Duplicate products are not allowed. Combine their quantities.");
            }
        }

        order.clearItems();

        BigDecimal total = BigDecimal.ZERO;

        for (OrderItemRequest request : requests) {

            if (request.quantity() == null || request.quantity() < 1) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Product quantity must be at least 1");
            }

            Product product = productRepository.findById(request.productId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Product not found: " + request.productId()));

            if (!Boolean.TRUE.equals(product.getActive())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Inactive product cannot be added: " + product.getName());
            }

            OrderItem item = new OrderItem();
            item.setProduct(product);
            item.setQuantity(request.quantity());
            item.setUnitPrice(product.getPrice());

            BigDecimal lineTotal = product.getPrice()
                    .multiply(BigDecimal.valueOf(request.quantity()));

            item.setLineTotal(lineTotal);
            order.addItem(item);

            total = total.add(lineTotal);
        }

        order.setTotalAmount(total);
    }

    private void calculateTotal(SalesOrder order) {

        BigDecimal total = order.getItems().stream()
                .map(OrderItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (total.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Order total must be greater than zero");
        }

        order.setTotalAmount(total);
    }

    private void deductStock(SalesOrder order) {

        List<OrderItem> items = order.getItems().stream()
                .sorted(Comparator.comparing(
                        item -> item.getProduct().getId()))
                .toList();

        for (OrderItem item : items) {

            Product product = productRepository
                    .findByIdForUpdate(item.getProduct().getId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException("Product not found"));

            int previous = product.getStockQuantity();
            int quantity = item.getQuantity();

            if (previous < quantity) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Insufficient stock for " + product.getName()
                                + ". Available: " + previous
                                + ", requested: " + quantity);
            }

            int updated = previous - quantity;

            // Keep the cost of this sale, even if the average changes later.
            item.setUnitCost(product.getAverageCost());

            product.setStockQuantity(updated);
            productRepository.save(product);

            notificationService.createLowStockAlert(product);

            saveMovement(
                    product,
                    -quantity,
                    previous,
                    updated,
                    "Stock deducted for completed order #" + order.getId(),
                    InventoryMovement.SALE,
                    item.getUnitCost(),
                    order.getId());
        }
    }

    private void restoreStock(SalesOrder order) {

        List<OrderItem> items = order.getItems().stream()
                .sorted(Comparator.comparing(
                        item -> item.getProduct().getId()))
                .toList();

        for (OrderItem item : items) {

            Product product = productRepository
                    .findByIdForUpdate(item.getProduct().getId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException("Product not found"));

            int previous = product.getStockQuantity();
            int updated = previous + item.getQuantity();

            // Returned units come back at the cost they were sold at.
            product.setAverageCost(InventoryCosting.averageAfterStockIn(
                    product.getAverageCost(),
                    previous,
                    item.getQuantity(),
                    item.getUnitCost()));
            product.setStockQuantity(updated);
            productRepository.save(product);

            saveMovement(
                    product,
                    item.getQuantity(),
                    previous,
                    updated,
                    "Stock restored after cancellation of order #" + order.getId(),
                    InventoryMovement.SALE_RETURN,
                    item.getUnitCost(),
                    order.getId());
        }
    }

    // Close the order's invoice so it is no longer owed or payable.
    // Payments already received stay on record and are flagged for refund.
    private void cancelInvoice(SalesOrder order) {

        invoiceRepository.findBySalesOrderIdForUpdate(order.getId())
                .ifPresent(invoice -> {

                    invoice.setPaymentStatus("CANCELLED");
                    invoice.setBalance(BigDecimal.ZERO);
                    invoiceRepository.save(invoice);

                    boolean refundDue = invoice.getPaidAmount()
                            .compareTo(BigDecimal.ZERO) > 0;

                    notificationService.create(
                            refundDue
                                    ? "Invoice Cancelled - Refund Due"
                                    : "Invoice Cancelled",
                            "Invoice " + invoice.getInvoiceNumber()
                                    + " was cancelled with order #"
                                    + order.getId() + "."
                                    + (refundDue
                                    ? " Refund due: "
                                            + invoice.getPaidAmount()
                                                    .toPlainString() + "."
                                    : ""),
                            "INVOICE",
                            invoice.getId()
                    );
                });
    }

    private void saveMovement(
            Product product,
            int change,
            int previous,
            int updated,
            String reason,
            String type,
            BigDecimal unitCost,
            Long orderId) {

        InventoryMovement movement = new InventoryMovement();
        movement.setProduct(product);
        movement.setQuantityChange(change);
        movement.setPreviousQuantity(previous);
        movement.setNewQuantity(updated);
        movement.setReason(reason);
        movement.setMovementType(type);
        movement.setUnitCost(unitCost);
        movement.setReferenceId(orderId);
        movement.setPerformedBy(getCurrentUserEmail());

        movementRepository.save(movement);
    }

    private String normalizeStatus(String status) {

        if (status == null || status.isBlank()) {
            return "Pending";
        }

        for (String allowed : ALLOWED_STATUSES) {
            if (allowed.equalsIgnoreCase(status.trim())) {
                return allowed;
            }
        }

        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid order status");
    }

    public void deleteOrder(Long id) {

        SalesOrder order = lockOrder(id);

        if ("Completed".equalsIgnoreCase(order.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Completed orders cannot be deleted. Cancel the order to restore stock.");
        }

        activityLogService.logActivity(
                getCurrentUserEmail(),
                "DELETE",
                "ORDER",
                order.getId(),
                "Deleted order #" + order.getId());

        salesOrderRepository.delete(order);
    }
}
