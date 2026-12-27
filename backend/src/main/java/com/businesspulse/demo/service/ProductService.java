
package com.businesspulse.demo.service;

import com.businesspulse.demo.entity.InventoryMovement;
import com.businesspulse.demo.entity.Product;
import com.businesspulse.demo.entity.ProductCategory;
import com.businesspulse.demo.repository.InventoryMovementRepository;
import com.businesspulse.demo.repository.ProductCategoryRepository;
import com.businesspulse.demo.repository.ProductImageRepository;
import com.businesspulse.demo.repository.ProductRepository;
import com.businesspulse.demo.repository.PurchaseOrderRepository;
import com.businesspulse.demo.repository.SalesOrderRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductCategoryRepository categoryRepository;
    private final ActivityLogService activityLogService;
    private final InventoryMovementRepository movementRepository;

    private final ProductImageRepository imageRepository;
    private final SalesOrderRepository salesOrderRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;

    public ProductService(
            ProductImageRepository imageRepository,
            ProductRepository productRepository,
            ProductCategoryRepository categoryRepository,
            ActivityLogService activityLogService,
            InventoryMovementRepository movementRepository,
            SalesOrderRepository salesOrderRepository,
            PurchaseOrderRepository purchaseOrderRepository) {
        this.salesOrderRepository = salesOrderRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.imageRepository = imageRepository;
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.activityLogService = activityLogService;
        this.movementRepository = movementRepository;
    }

    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    public List<Product> getActiveProducts() {
        return productRepository.findByActiveTrue();
    }

    public Product getProductById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found with ID: " + id
                ));
    }

    public Product getProductBySku(String sku) {
        return productRepository.findBySkuIgnoreCase(sku)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found with SKU: " + sku
                ));
    }

    @Transactional
    public Product createProduct(Product product) {

        String sku = product.getSku().trim();

        if (productRepository.existsBySkuIgnoreCase(sku)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Product SKU already exists"
            );
        }

        product.setName(product.getName().trim());
        product.setSku(sku);
        product.setCategory(resolveCategory(product.getCategory()));

        Product saved = productRepository.save(product);

        saveOpeningStock(saved);

        activityLogService.logActivity(
                "CREATE",
                "PRODUCT",
                saved.getId(),
                "Created product: " + saved.getName()
        );

        return saved;
    }

    // Stock, cost and reorder quantity are changed through inventory only.
    @Transactional
    public Product updateProduct(Long id, Product updatedProduct) {

        // Locked, so saving details cannot overwrite a stock change made
        // by an order or purchase at the same moment.
        Product existingProduct = productRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found with ID: " + id
                ));

        String sku = updatedProduct.getSku().trim();

        if (productRepository.existsBySkuIgnoreCaseAndIdNot(sku, id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Product SKU already exists"
            );
        }

        existingProduct.setName(updatedProduct.getName().trim());
        existingProduct.setSku(sku);
        existingProduct.setDescription(updatedProduct.getDescription());
        existingProduct.setCategory(resolveCategory(updatedProduct.getCategory()));
        existingProduct.setPrice(updatedProduct.getPrice());
        existingProduct.setLowStockThreshold(updatedProduct.getLowStockThreshold());
        existingProduct.setActive(updatedProduct.getActive());

        Product saved = productRepository.save(existingProduct);

        activityLogService.logActivity(
                "UPDATE",
                "PRODUCT",
                saved.getId(),
                "Updated product: " + saved.getName()
        );

        return saved;
    }

    @Transactional
    public void deleteProduct(Long id) {
        Product product = getProductById(id);

        // A product whose only history is its opening stock was never used.
        boolean used = salesOrderRepository.existsByProductId(id)
                || purchaseOrderRepository.existsByProductId(id)
                || movementRepository.countByProductId(id)
                != movementRepository.countByProductIdAndMovementType(
                        id, InventoryMovement.OPENING);

        if (used) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This product has orders, purchases or stock history. "
                            + "Deactivate it instead of deleting."
            );
        }

        movementRepository.deleteByProductId(id);

        imageRepository.deleteById(id);
        productRepository.delete(product);

        activityLogService.logActivity(
                "DELETE",
                "PRODUCT",
                id,
                "Deleted product: " + product.getName()
        );
    }

    public List<Product> searchProducts(String name) {
        return productRepository.findByNameContainingIgnoreCase(name);
    }

    public List<Product> getProductsByCategory(Long categoryId) {

        if (!categoryRepository.existsById(categoryId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Product category not found"
            );
        }

        return productRepository.findByCategoryId(categoryId);
    }

    public List<Product> getLowStockProducts() {
        return productRepository.findLowStockProducts();
    }

    // Record the starting stock, so the history explains the full quantity.
    private void saveOpeningStock(Product product) {

        if (product.getStockQuantity() == 0) {
            return;
        }

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        InventoryMovement movement = new InventoryMovement();
        movement.setProduct(product);
        movement.setQuantityChange(product.getStockQuantity());
        movement.setPreviousQuantity(0);
        movement.setNewQuantity(product.getStockQuantity());
        movement.setReason("Opening stock");
        movement.setMovementType(InventoryMovement.OPENING);
        movement.setUnitCost(product.getAverageCost());
        movement.setPerformedBy(
                authentication == null ? "SYSTEM" : authentication.getName());

        movementRepository.save(movement);
    }

    private ProductCategory resolveCategory(ProductCategory category) {

        if (category == null || category.getId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Product category is required"
            );
        }

        ProductCategory existingCategory = categoryRepository.findById(category.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product category not found"
                ));

        if (!existingCategory.getActive()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot assign an inactive category to a product"
            );
        }

        return existingCategory;
    }
}
