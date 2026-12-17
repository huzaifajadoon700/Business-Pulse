
package com.businesspulse.demo.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;

import java.time.LocalDate;
import java.util.List;

public record SalesOrderRequest(
        @NotNull(message = "Customer ID is required")
        Long customerId,

        LocalDate orderDate,

        String status,

        String notes,

        @NotEmpty(message = "An order must contain at least one product")
        List<@Valid OrderItemRequest> items
) {}
