package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.AdjustmentAuditResponse;
import com.businesspulse.demo.dto.InventoryAnalyticsResponse;
import com.businesspulse.demo.dto.ReorderSuggestionResponse;
import com.businesspulse.demo.dto.StockMovementReportResponse;
import com.businesspulse.demo.dto.StockValuationResponse;
import com.businesspulse.demo.entity.InventoryMovement;
import com.businesspulse.demo.entity.Product;
import com.businesspulse.demo.repository.InventoryMovementRepository;
import com.businesspulse.demo.repository.ProductRepository;
import com.businesspulse.demo.repository.PurchaseOrderRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryReportServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private InventoryMovementRepository movementRepository;

    @Mock
    private PurchaseOrderRepository purchaseOrderRepository;

    @InjectMocks
    private InventoryReportService reportService;

    private Product product(long id, int stock, String cost, int ageInDays) {
        Product product = new Product();
        product.setId(id);
        product.setName("Product " + id);
        product.setSku("SKU-" + id);
        product.setPrice(new BigDecimal("150.00"));
        product.setStockQuantity(stock);
        product.setAverageCost(cost == null ? null : new BigDecimal(cost));
        ReflectionTestUtils.setField(
                product, "createdAt", LocalDateTime.now().minusDays(ageInDays));
        return product;
    }

    private InventoryMovement movement(
            Product product, String type, int change, String cost) {
        InventoryMovement movement = new InventoryMovement();
        movement.setProduct(product);
        movement.setMovementType(type);
        movement.setQuantityChange(change);
        movement.setPreviousQuantity(100);
        movement.setNewQuantity(100 + change);
        movement.setReason("=Test");
        movement.setUnitCost(cost == null ? null : new BigDecimal(cost));
        ReflectionTestUtils.setField(movement, "createdAt", LocalDateTime.now());
        return movement;
    }

    private void givenMovements(InventoryMovement... movements) {
        when(movementRepository.findInPeriod(any(), any()))
                .thenReturn(List.of(movements));
    }

    @Test
    void valuationDoesNotCountProfitWhenCostIsUnknown() {
        when(productRepository.findAll()).thenReturn(List.of(
                product(1, 10, "100.0000", 1),
                product(2, 4, null, 1),
                product(3, 0, "100.0000", 1)));

        StockValuationResponse report = reportService.getValuation();

        assertEquals(14, report.totalUnits());
        assertEquals(new BigDecimal("1000.00"), report.costValue());
        assertEquals(new BigDecimal("2100.00"), report.retailValue());
        assertEquals(new BigDecimal("500.00"), report.potentialProfit());
        assertEquals(1, report.productsWithoutCost());
        assertEquals(2, report.items().size());
        assertNull(report.items().get(1).costValue());
    }

    @Test
    void movementReportFiltersAndTotals() {
        Product first = product(1, 10, "100.0000", 1);
        givenMovements(
                movement(first, InventoryMovement.SALE, -3, "100.0000"),
                movement(first, InventoryMovement.PURCHASE, 8, "90.0000"),
                movement(product(2, 1, null, 1), InventoryMovement.SALE, -1, null));

        StockMovementReportResponse all =
                reportService.getMovementReport(null, null, null, null);
        assertEquals(8, all.unitsIn());
        assertEquals(4, all.unitsOut());
        assertEquals(4, all.netChange());
        assertEquals(2, all.types().size());

        StockMovementReportResponse filtered =
                reportService.getMovementReport(null, null, "sale", 1L);
        assertEquals(1, filtered.movementCount());
        assertEquals(new BigDecimal("-300.00"),
                filtered.movements().get(0).totalValue());
    }

    @Test
    void wrongDateRangeIsRejected() {
        LocalDate today = LocalDate.now();
        assertThrows(ResponseStatusException.class, () ->
                reportService.getMovementReport(
                        today, today.minusDays(1), null, null));
    }

    @Test
    void auditCountsOnlyManualAdjustments() {
        Product product = product(1, 10, "100.0000", 1);
        InventoryMovement damaged = movement(
                product, InventoryMovement.ADJUSTMENT, -2, "100.0000");
        damaged.setAdjustmentCategory("DAMAGED");
        damaged.setPerformedBy("admin@example.com");
        givenMovements(
                damaged,
                movement(product, InventoryMovement.ADJUSTMENT, 5, "100.0000"),
                movement(product, InventoryMovement.ADJUSTMENT, -1, null),
                movement(product, InventoryMovement.SALE, -4, "100.0000"));

        AdjustmentAuditResponse audit =
                reportService.getAdjustmentAudit(null, null);

        assertEquals(3, audit.adjustmentCount());
        assertEquals(5, audit.unitsAdded());
        assertEquals(3, audit.unitsRemoved());
        assertEquals(new BigDecimal("200.00"), audit.valueRemoved());
        assertEquals(1, audit.removalsWithoutCost());
        assertEquals("admin@example.com",
                audit.adjustments().get(0).performedBy());
    }

    private ReorderSuggestionResponse suggest(
            int stock, int level, Integer reorderQuantity, long onOrder) {
        Product product = product(1, stock, "20.0000", 1);
        product.setLowStockThreshold(level);
        product.setReorderQuantity(reorderQuantity);
        when(productRepository.findLowStockProducts())
                .thenReturn(List.of(product));
        when(purchaseOrderRepository.getUnitsOnOrder())
                .thenReturn(List.<Object[]>of(new Object[]{1L, onOrder}));
        when(purchaseOrderRepository.findPurchaseHistory(any()))
                .thenReturn(List.of());
        return reportService.getReorderSuggestions().get(0);
    }

    @Test
    void reorderQuantityRules() {
        // Up to twice the level when no quantity is set
        assertEquals(17, suggest(3, 10, null, 0).suggestedQuantity());
        assertEquals(new BigDecimal("340.00"),
                suggest(3, 10, null, 0).estimatedCost());
        assertEquals(50, suggest(3, 10, 50, 0).suggestedQuantity());
        // A small reorder quantity must still lift stock above the level
        assertEquals(8, suggest(3, 10, 2, 0).suggestedQuantity());
        // Already ordered enough, or only partly
        assertEquals(0, suggest(3, 10, null, 20).suggestedQuantity());
        assertEquals(12, suggest(3, 10, null, 5).suggestedQuantity());
        assertEquals(1, suggest(0, 0, null, 0).suggestedQuantity());
    }

    @Test
    void analyticsWorksOutSalesSpeedAndStatus() {
        Product selling = product(1, 10, "100.0000", 9);
        Product notSelling = product(2, 5, "20.0000", 200);
        Product fresh = product(3, 5, "20.0000", 2);
        Product empty = product(4, 0, "20.0000", 200);
        when(productRepository.findAll())
                .thenReturn(List.of(notSelling, selling, fresh, empty));
        when(movementRepository.getLastSaleTimes()).thenReturn(List.of());
        givenMovements(
                movement(selling, InventoryMovement.SALE, -12, "100.0000"),
                movement(selling, InventoryMovement.SALE_RETURN, 2, "100.0000"),
                movement(selling, InventoryMovement.PURCHASE, 30, "100.0000"));

        InventoryAnalyticsResponse report = reportService.getAnalytics(90);

        assertEquals(10, report.unitsSold());
        assertEquals(new BigDecimal("1000.00"), report.costOfUnitsSold());
        assertEquals(new BigDecimal("100.00"), report.notSellingValue());
        assertEquals(6, report.monthlyFlow().size());
        assertEquals(32, report.monthlyFlow().get(5).unitsIn());

        // 10 sold over the 10 days since it was added
        InventoryAnalyticsResponse.ProductPerformance best =
                report.products().get(0);
        assertEquals(new BigDecimal("1.00"), best.averageDailySales());
        assertEquals(10, best.daysOfStockLeft());
        assertEquals(
                List.of("RUNNING_OUT", "NOT_SELLING", "NEW", "OUT_OF_STOCK"),
                report.products().stream()
                        .map(InventoryAnalyticsResponse.ProductPerformance::status)
                        .toList());

        assertThrows(ResponseStatusException.class,
                () -> reportService.getAnalytics(0));
    }

    @Test
    void exportsAreCreatedAndTypedFormulasAreNotRun() {
        givenMovements(movement(
                product(1, 10, null, 1), InventoryMovement.SALE, -3, null));
        InventoryExportService exportService =
                new InventoryExportService(reportService);

        String csv = new String(exportService.exportMovements(
                "csv", null, null, null, null), StandardCharsets.UTF_8);
        assertTrue(csv.contains("\"-3\""));
        assertTrue(csv.contains("\"'=Test\""));

        byte[] pdf = exportService.exportMovements(
                "pdf", null, null, null, null);
        assertEquals("%PDF", new String(pdf, 0, 4, StandardCharsets.US_ASCII));

        assertThrows(ResponseStatusException.class, () ->
                exportService.exportMovements("xls", null, null, null, null));
    }
}
