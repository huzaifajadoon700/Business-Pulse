package com.businesspulse.demo.config;

import com.businesspulse.demo.repository.InventoryMovementRepository;
import com.businesspulse.demo.repository.ProductRepository;
import com.businesspulse.demo.repository.PurchaseOrderRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

// Fills in the inventory data that older records do not have.
// It only touches empty values, so running it at every start is safe.
@Component
public class InventoryDataInitializer implements ApplicationRunner {

    private static final Logger log =
            LoggerFactory.getLogger(InventoryDataInitializer.class);

    private final InventoryMovementRepository movementRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final ProductRepository productRepository;

    public InventoryDataInitializer(
            InventoryMovementRepository movementRepository,
            PurchaseOrderRepository purchaseOrderRepository,
            ProductRepository productRepository) {
        this.movementRepository = movementRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.productRepository = productRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {

        int movements = movementRepository.fillMissingMovementTypes();

        // Start from the average price paid in earlier purchases.
        List<Object[]> costs = purchaseOrderRepository
                .getReceivedCostForProductsWithoutCost();

        for (Object[] row : costs) {
            BigDecimal averageCost = new BigDecimal(row[1].toString()).divide(
                    new BigDecimal(row[2].toString()), 4, RoundingMode.HALF_UP);

            productRepository.findByIdForUpdate((Long) row[0])
                    .ifPresent(product -> product.setAverageCost(averageCost));
        }

        if (movements > 0 || !costs.isEmpty()) {
            log.info("Inventory data updated: {} movements, {} product costs",
                    movements, costs.size());
        }
    }
}
