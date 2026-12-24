package com.businesspulse.demo.service;

import com.businesspulse.demo.dto.AdjustmentAuditResponse;
import com.businesspulse.demo.dto.InventoryAnalyticsResponse;
import com.businesspulse.demo.dto.ReorderSuggestionResponse;
import com.businesspulse.demo.dto.StockMovementReportResponse;
import com.businesspulse.demo.dto.StockValuationResponse;
import com.businesspulse.demo.entity.InventoryMovement;
import com.businesspulse.demo.entity.Product;
import com.businesspulse.demo.entity.PurchaseOrderItem;
import com.businesspulse.demo.entity.Supplier;
import com.businesspulse.demo.repository.InventoryMovementRepository;
import com.businesspulse.demo.repository.ProductRepository;
import com.businesspulse.demo.repository.PurchaseOrderRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class InventoryReportService {

    private static final LocalDate EARLIEST = LocalDate.of(1970, 1, 1);
    private static final int TREND_MONTHS = 6;
    private static final int NEW_PRODUCT_DAYS = 30;
    private static final int RUNNING_OUT_DAYS = 14;
    private static final int OVERSTOCKED_DAYS = 180;

    private final ProductRepository productRepository;
    private final InventoryMovementRepository movementRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;

    public InventoryReportService(
            ProductRepository productRepository,
            InventoryMovementRepository movementRepository,
            PurchaseOrderRepository purchaseOrderRepository) {
        this.productRepository = productRepository;
        this.movementRepository = movementRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
    }

    // Inactive products are included, because their stock is still owned.
    public StockValuationResponse getValuation() {

        List<StockValuationResponse.Item> items = productRepository.findAll()
                .stream()
                .filter(product -> product.getStockQuantity() > 0)
                .map(this::toValuationItem)
                .sorted(Comparator.comparing(
                        StockValuationResponse.Item::costValue,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        List<StockValuationResponse.CategoryValue> categories = items.stream()
                .collect(Collectors.groupingBy(
                        StockValuationResponse.Item::category,
                        TreeMap::new,
                        Collectors.toList()))
                .entrySet().stream()
                .map(entry -> new StockValuationResponse.CategoryValue(
                        entry.getKey(),
                        entry.getValue().stream()
                                .mapToLong(StockValuationResponse.Item::stockQuantity)
                                .sum(),
                        sum(entry.getValue().stream()
                                .map(StockValuationResponse.Item::costValue).toList()),
                        sum(entry.getValue().stream()
                                .map(StockValuationResponse.Item::retailValue).toList())))
                .toList();

        return new StockValuationResponse(
                items.stream()
                        .mapToLong(StockValuationResponse.Item::stockQuantity)
                        .sum(),
                sum(items.stream()
                        .map(StockValuationResponse.Item::costValue).toList()),
                sum(items.stream()
                        .map(StockValuationResponse.Item::retailValue).toList()),
                // Only products with a known cost, so profit is not overstated
                sum(items.stream()
                        .map(StockValuationResponse.Item::potentialProfit).toList()),
                (int) items.stream()
                        .filter(item -> item.averageCost() == null)
                        .count(),
                categories,
                items);
    }

    private StockValuationResponse.Item toValuationItem(Product product) {

        BigDecimal costValue = InventoryCosting.value(
                product.getAverageCost(), product.getStockQuantity());
        BigDecimal retailValue = InventoryCosting.value(
                product.getPrice(), product.getStockQuantity());

        return new StockValuationResponse.Item(
                product.getId(),
                product.getName(),
                product.getSku(),
                categoryName(product),
                Boolean.TRUE.equals(product.getActive()),
                product.getStockQuantity(),
                product.getAverageCost(),
                product.getPrice(),
                costValue,
                retailValue,
                costValue == null ? null : retailValue.subtract(costValue));
    }

    public StockMovementReportResponse getMovementReport(
            LocalDate from, LocalDate to, String type, Long productId) {

        List<InventoryMovement> movements = findMovements(from, to).stream()
                .filter(movement -> type == null || type.isBlank()
                        || type.equalsIgnoreCase(movement.getMovementType()))
                .filter(movement -> productId == null
                        || productId.equals(movement.getProduct().getId()))
                .toList();

        List<StockMovementReportResponse.TypeTotal> types = movements.stream()
                .collect(Collectors.groupingBy(
                        InventoryMovement::getMovementType,
                        TreeMap::new,
                        Collectors.toList()))
                .entrySet().stream()
                .map(entry -> new StockMovementReportResponse.TypeTotal(
                        entry.getKey(),
                        entry.getValue().size(),
                        unitsIn(entry.getValue()),
                        unitsOut(entry.getValue())))
                .toList();

        long unitsIn = unitsIn(movements);
        long unitsOut = unitsOut(movements);

        return new StockMovementReportResponse(
                movements.size(),
                unitsIn,
                unitsOut,
                unitsIn - unitsOut,
                types,
                movements.stream().map(this::toMovement).toList());
    }

    private StockMovementReportResponse.Movement toMovement(
            InventoryMovement movement) {

        return new StockMovementReportResponse.Movement(
                movement.getId(),
                movement.getCreatedAt(),
                movement.getProduct().getId(),
                movement.getProduct().getName(),
                movement.getProduct().getSku(),
                movement.getMovementType(),
                movement.getPreviousQuantity(),
                movement.getQuantityChange(),
                movement.getNewQuantity(),
                movement.getUnitCost(),
                movementValue(movement),
                movement.getReason());
    }

    public AdjustmentAuditResponse getAdjustmentAudit(
            LocalDate from, LocalDate to) {

        List<InventoryMovement> adjustments = findMovements(from, to).stream()
                .filter(movement -> InventoryMovement.ADJUSTMENT
                        .equals(movement.getMovementType()))
                .toList();

        List<AdjustmentAuditResponse.CategoryTotal> categories =
                adjustments.stream()
                        .collect(Collectors.groupingBy(
                                this::adjustmentCategory,
                                TreeMap::new,
                                Collectors.toList()))
                        .entrySet().stream()
                        .map(entry -> new AdjustmentAuditResponse.CategoryTotal(
                                entry.getKey(),
                                entry.getValue().size(),
                                unitsIn(entry.getValue()),
                                unitsOut(entry.getValue()),
                                valueRemoved(entry.getValue())))
                        .toList();

        return new AdjustmentAuditResponse(
                adjustments.size(),
                unitsIn(adjustments),
                unitsOut(adjustments),
                valueRemoved(adjustments),
                (int) adjustments.stream()
                        .filter(movement -> movement.getQuantityChange() < 0
                                && movement.getUnitCost() == null)
                        .count(),
                categories,
                adjustments.stream()
                        .map(movement -> new AdjustmentAuditResponse.Adjustment(
                                movement.getId(),
                                movement.getCreatedAt(),
                                movement.getProduct().getName(),
                                movement.getProduct().getSku(),
                                adjustmentCategory(movement),
                                movement.getPreviousQuantity(),
                                movement.getQuantityChange(),
                                movement.getNewQuantity(),
                                movement.getUnitCost(),
                                movementValue(movement),
                                movement.getReason(),
                                movement.getPerformedBy()))
                        .toList());
    }

    // Active products at or below their reorder level.
    public List<ReorderSuggestionResponse> getReorderSuggestions() {

        List<Product> products = productRepository.findLowStockProducts();

        if (products.isEmpty()) {
            return List.of();
        }

        Map<Long, Long> onOrder = purchaseOrderRepository.getUnitsOnOrder()
                .stream()
                .collect(Collectors.toMap(
                        row -> (Long) row[0],
                        row -> ((Number) row[1]).longValue()));

        Map<Long, PurchaseOrderItem> lastPurchases = purchaseOrderRepository
                .findPurchaseHistory(
                        products.stream().map(Product::getId).toList())
                .stream()
                .collect(Collectors.toMap(
                        item -> item.getProduct().getId(),
                        item -> item,
                        (latest, older) -> latest));

        return products.stream()
                .map(product -> toSuggestion(
                        product,
                        onOrder.getOrDefault(product.getId(), 0L),
                        lastPurchases.get(product.getId())))
                .toList();
    }

    private ReorderSuggestionResponse toSuggestion(
            Product product, long onOrder, PurchaseOrderItem lastPurchase) {

        long suggested = suggestedQuantity(product, onOrder);

        BigDecimal unitCost = lastPurchase != null
                ? lastPurchase.getUnitCost()
                : product.getAverageCost();

        Supplier supplier = lastPurchase == null
                ? null
                : lastPurchase.getPurchaseOrder().getSupplier();

        return new ReorderSuggestionResponse(
                product.getId(),
                product.getName(),
                product.getSku(),
                categoryName(product),
                product.getStockQuantity(),
                product.getLowStockThreshold(),
                product.getReorderQuantity(),
                onOrder,
                suggested,
                supplier == null ? null : supplier.getId(),
                supplier == null ? null : supplier.getName(),
                unitCost,
                InventoryCosting.value(unitCost, suggested));
    }

    // Nothing is suggested when open purchase orders already lift the stock
    // above the reorder level. Otherwise use the chosen reorder quantity, or
    // enough to reach twice the reorder level when none is set.
    private long suggestedQuantity(Product product, long onOrder) {

        long available = product.getStockQuantity() + onOrder;
        long level = product.getLowStockThreshold();

        if (available > level) {
            return 0;
        }

        long minimum = level + 1 - available;
        long wanted = product.getReorderQuantity() != null
                ? product.getReorderQuantity()
                : level * 2 - available;

        return Math.max(minimum, wanted);
    }

    public InventoryAnalyticsResponse getAnalytics(int days) {

        if (days < 7 || days > 365) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Period must be between 7 and 365 days");
        }

        LocalDate today = LocalDate.now();

        Map<Long, List<InventoryMovement>> sales =
                findMovements(today.minusDays(days - 1L), today).stream()
                        .filter(this::isSaleOrReturn)
                        .collect(Collectors.groupingBy(
                                movement -> movement.getProduct().getId()));

        Map<Long, LocalDateTime> lastSales = new HashMap<>();
        movementRepository.getLastSaleTimes().forEach(row ->
                lastSales.put((Long) row[0], (LocalDateTime) row[1]));

        List<InventoryAnalyticsResponse.ProductPerformance> products =
                productRepository.findAll().stream()
                        .filter(product -> Boolean.TRUE.equals(product.getActive())
                                || product.getStockQuantity() > 0)
                        .map(product -> toPerformance(
                                product,
                                sales.getOrDefault(product.getId(), List.of()),
                                lastSales.get(product.getId()),
                                days,
                                today))
                        .sorted(Comparator.comparingLong(
                                InventoryAnalyticsResponse.ProductPerformance::unitsSold)
                                .reversed())
                        .toList();

        List<InventoryMovement> allSales = sales.values().stream()
                .flatMap(Collection::stream)
                .toList();

        return new InventoryAnalyticsResponse(
                days,
                netUnitsSold(allSales),
                sum(allSales.stream()
                        .map(this::movementValue)
                        .filter(Objects::nonNull)
                        .map(BigDecimal::negate)
                        .toList()),
                countStatus(products, "OUT_OF_STOCK"),
                countStatus(products, "RUNNING_OUT"),
                countStatus(products, "NOT_SELLING"),
                sum(products.stream()
                        .filter(product -> "NOT_SELLING".equals(product.status()))
                        .map(InventoryAnalyticsResponse.ProductPerformance::stockValue)
                        .toList()),
                getMonthlyFlow(today),
                products);
    }

    private InventoryAnalyticsResponse.ProductPerformance toPerformance(
            Product product,
            List<InventoryMovement> sales,
            LocalDateTime lastSoldAt,
            int days,
            LocalDate today) {

        // A product added last week should not be averaged over 90 days.
        long age = ChronoUnit.DAYS.between(
                product.getCreatedAt().toLocalDate(), today) + 1;
        long window = Math.max(1, Math.min(days, age));

        long sold = Math.max(0, netUnitsSold(sales));
        int stock = product.getStockQuantity();

        Long daysLeft = sold == 0 ? null : stock * window / sold;

        String status;
        if (stock == 0) {
            status = "OUT_OF_STOCK";
        } else if (sold == 0) {
            status = age < NEW_PRODUCT_DAYS ? "NEW" : "NOT_SELLING";
        } else if (daysLeft <= RUNNING_OUT_DAYS) {
            status = "RUNNING_OUT";
        } else if (daysLeft > OVERSTOCKED_DAYS) {
            status = "OVERSTOCKED";
        } else {
            status = "HEALTHY";
        }

        return new InventoryAnalyticsResponse.ProductPerformance(
                product.getId(),
                product.getName(),
                product.getSku(),
                stock,
                sold,
                BigDecimal.valueOf(sold).divide(
                        BigDecimal.valueOf(window), 2, RoundingMode.HALF_UP),
                daysLeft,
                lastSoldAt,
                InventoryCosting.value(product.getAverageCost(), stock),
                status);
    }

    // The last months, including months without any movement.
    private List<InventoryAnalyticsResponse.MonthlyFlow> getMonthlyFlow(
            LocalDate today) {

        YearMonth current = YearMonth.from(today);
        YearMonth first = current.minusMonths(TREND_MONTHS - 1L);

        Map<YearMonth, List<InventoryMovement>> byMonth =
                findMovements(first.atDay(1), today).stream()
                        .collect(Collectors.groupingBy(movement ->
                                YearMonth.from(movement.getCreatedAt())));

        List<InventoryAnalyticsResponse.MonthlyFlow> result = new ArrayList<>();

        for (YearMonth month = first;
             !month.isAfter(current);
             month = month.plusMonths(1)) {

            List<InventoryMovement> movements =
                    byMonth.getOrDefault(month, List.of());

            result.add(new InventoryAnalyticsResponse.MonthlyFlow(
                    month.toString(),
                    unitsIn(movements),
                    unitsOut(movements)));
        }

        return result;
    }

    private List<InventoryMovement> findMovements(
            LocalDate from, LocalDate to) {

        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "From date cannot be after to date");
        }

        return movementRepository.findInPeriod(
                (from == null ? EARLIEST : from).atStartOfDay(),
                (to == null ? LocalDate.now() : to).plusDays(1).atStartOfDay());
    }

    private boolean isSaleOrReturn(InventoryMovement movement) {
        return InventoryMovement.SALE.equals(movement.getMovementType())
                || InventoryMovement.SALE_RETURN.equals(movement.getMovementType());
    }

    // Sales reduce stock, so the total is negative until it is flipped.
    private long netUnitsSold(List<InventoryMovement> sales) {
        return -sales.stream()
                .mapToLong(InventoryMovement::getQuantityChange)
                .sum();
    }

    private long unitsIn(List<InventoryMovement> movements) {
        return movements.stream()
                .mapToLong(InventoryMovement::getQuantityChange)
                .filter(change -> change > 0)
                .sum();
    }

    private long unitsOut(List<InventoryMovement> movements) {
        return -movements.stream()
                .mapToLong(InventoryMovement::getQuantityChange)
                .filter(change -> change < 0)
                .sum();
    }

    private BigDecimal valueRemoved(List<InventoryMovement> movements) {
        return sum(movements.stream()
                .filter(movement -> movement.getQuantityChange() < 0)
                .map(this::movementValue)
                .toList()).negate();
    }

    private BigDecimal movementValue(InventoryMovement movement) {
        return InventoryCosting.value(
                movement.getUnitCost(), movement.getQuantityChange());
    }

    private String adjustmentCategory(InventoryMovement movement) {
        return movement.getAdjustmentCategory() == null
                ? "OTHER"
                : movement.getAdjustmentCategory();
    }

    private String categoryName(Product product) {
        return product.getCategory() == null
                ? "Uncategorised"
                : product.getCategory().getName();
    }

    private int countStatus(
            List<InventoryAnalyticsResponse.ProductPerformance> products,
            String status) {
        return (int) products.stream()
                .filter(product -> status.equals(product.status()))
                .count();
    }

    // Adds the known values and skips unknown ones.
    private BigDecimal sum(Collection<BigDecimal> values) {
        return values.stream()
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }
}
