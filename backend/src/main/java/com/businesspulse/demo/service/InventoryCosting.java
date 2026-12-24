package com.businesspulse.demo.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

// Weighted average cost rules shared by purchases, sales and adjustments.
public final class InventoryCosting {

    private static final int COST_SCALE = 4;

    private InventoryCosting() {
    }

    // New average cost after adding stock at the given cost per unit.
    public static BigDecimal averageAfterStockIn(
            BigDecimal currentCost,
            int currentQuantity,
            int addedQuantity,
            BigDecimal addedUnitCost) {

        if (addedUnitCost == null) {
            return currentCost;
        }

        // With no known cost, value the existing units at the new cost too.
        if (currentCost == null || currentQuantity <= 0) {
            return addedUnitCost.setScale(COST_SCALE, RoundingMode.HALF_UP);
        }

        BigDecimal currentValue = currentCost
                .multiply(BigDecimal.valueOf(currentQuantity));
        BigDecimal addedValue = addedUnitCost
                .multiply(BigDecimal.valueOf(addedQuantity));

        return currentValue.add(addedValue).divide(
                BigDecimal.valueOf((long) currentQuantity + addedQuantity),
                COST_SCALE,
                RoundingMode.HALF_UP);
    }

    // Money value of a number of units, or null when the cost is not known.
    public static BigDecimal value(BigDecimal unitCost, long quantity) {
        return unitCost == null
                ? null
                : unitCost.multiply(BigDecimal.valueOf(quantity))
                        .setScale(2, RoundingMode.HALF_UP);
    }
}
