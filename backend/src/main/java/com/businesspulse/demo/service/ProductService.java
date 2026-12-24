
package com.businesspulse.demo.service;

import com.businesspulse.demo.entity.Product;
import com.businesspulse.demo.entity.ProductCategory;
import com.businesspulse.demo.repository.ProductCategoryRepository;
import com.businesspulse.demo.repository.ProductRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductCategoryRepository categoryRepository;
    private final ActivityLogService activityLogService;

    public ProductService(
            ProductRepository productRepository,
            ProductCategoryRepository categoryRepository,
            ActivityLogService activityLogService) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.activityLogService = activityLogService;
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

        activityLogService.logActivity(
                "CREATE",
                "PRODUCT",
                saved.getId(),
                "Created product: " + saved.getName()
        );

        return saved;
    }

    public Product updateProduct(Long id, Product updatedProduct) {

        Product existingProduct = getProductById(id);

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

    public void deleteProduct(Long id) {
        Product product = getProductById(id);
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
