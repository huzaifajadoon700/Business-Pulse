
package com.businesspulse.demo.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "inventory_movements")
public class InventoryMovement {

    public static final String OPENING = "OPENING";
    public static final String PURCHASE = "PURCHASE";
    public static final String SALE = "SALE";
    public static final String SALE_RETURN = "SALE_RETURN";
    public static final String ADJUSTMENT = "ADJUSTMENT";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private Integer quantityChange;

    @Column(nullable = false)
    private Integer previousQuantity;

    @Column(nullable = false)
    private Integer newQuantity;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(length = 20)
    private String movementType;

    // Only used for manual adjustments, for example DAMAGED
    @Column(length = 30)
    private String adjustmentCategory;

    // Cost per unit at the time of the movement. Empty if it was not known.
    @Column(precision = 14, scale = 4)
    private BigDecimal unitCost;

    // ID of the sales order or purchase order behind the movement
    private Long referenceId;

    // Shown to admins only, through the adjustment audit
    @JsonIgnore
    private String performedBy;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public InventoryMovement() {
    }

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public Integer getQuantityChange() {
        return quantityChange;
    }

    public void setQuantityChange(Integer quantityChange) {
        this.quantityChange = quantityChange;
    }

    public Integer getPreviousQuantity() {
        return previousQuantity;
    }

    public void setPreviousQuantity(Integer previousQuantity) {
        this.previousQuantity = previousQuantity;
    }

    public Integer getNewQuantity() {
        return newQuantity;
    }

    public void setNewQuantity(Integer newQuantity) {
        this.newQuantity = newQuantity;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getMovementType() {
        return movementType;
    }

    public void setMovementType(String movementType) {
        this.movementType = movementType;
    }

    public String getAdjustmentCategory() {
        return adjustmentCategory;
    }

    public void setAdjustmentCategory(String adjustmentCategory) {
        this.adjustmentCategory = adjustmentCategory;
    }

    public BigDecimal getUnitCost() {
        return unitCost;
    }

    public void setUnitCost(BigDecimal unitCost) {
        this.unitCost = unitCost;
    }

    public Long getReferenceId() {
        return referenceId;
    }

    public void setReferenceId(Long referenceId) {
        this.referenceId = referenceId;
    }

    public String getPerformedBy() {
        return performedBy;
    }

    public void setPerformedBy(String performedBy) {
        this.performedBy = performedBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
