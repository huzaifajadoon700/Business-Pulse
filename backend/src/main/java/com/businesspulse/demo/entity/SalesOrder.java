
package com.businesspulse.demo.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

@Entity
@Table(name = "orders")
public class SalesOrder {

    private static final Set<String> ALLOWED_STATUSES = Set.of(
            "Pending",
            "Processing",
            "Completed",
            "Cancelled"
    );

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "Customer is required")
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @NotNull(message = "Order date is required")
    private LocalDate orderDate;

    @NotNull(message = "Total amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
    @Column(precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @NotBlank(message = "Order status is required")
    @Column(nullable = false)
    private String status;

    @Column(length = 1000)
    private String notes;

    public SalesOrder() {
    }

    @PrePersist
    public void onCreate() {
        if (orderDate == null) {
            orderDate = LocalDate.now();
        }

        if (status == null || status.isBlank()) {
            status = "Pending";
        } else {
            status = normalizeStatus(status);
        }
    }

    @PreUpdate
    public void onUpdate() {
        if (status != null && !status.isBlank()) {
            status = normalizeStatus(status);
        }
    }

    private String normalizeStatus(String status) {
        String normalized = status.trim();

        for (String allowedStatus : ALLOWED_STATUSES) {
            if (allowedStatus.equalsIgnoreCase(normalized)) {
                return allowedStatus;
            }
        }

        throw new IllegalArgumentException(
                "Invalid order status. Allowed statuses: Pending, Processing, Completed, Cancelled"
        );
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public LocalDate getOrderDate() {
        return orderDate;
    }

    public void setOrderDate(LocalDate orderDate) {
        this.orderDate = orderDate;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
