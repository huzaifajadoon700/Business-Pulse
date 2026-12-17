
package com.businesspulse.demo.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public class PurchaseReceiveRequest {

    @NotEmpty(message = "At least one item is required")
    @Valid
    private List<PurchaseReceiveItemRequest> items;

    public List<PurchaseReceiveItemRequest> getItems() {
        return items;
    }

    public void setItems(List<PurchaseReceiveItemRequest> items) {
        this.items = items;
    }
}
