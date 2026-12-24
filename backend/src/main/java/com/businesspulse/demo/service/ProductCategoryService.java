
package com.businesspulse.demo.service;

import com.businesspulse.demo.entity.ProductCategory;
import com.businesspulse.demo.repository.ProductCategoryRepository;
import com.businesspulse.demo.repository.ProductRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class ProductCategoryService {

    private final ProductCategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ActivityLogService activityLogService;

    public ProductCategoryService(
            ProductCategoryRepository categoryRepository,
            ProductRepository productRepository,
            ActivityLogService activityLogService) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.activityLogService = activityLogService;
    }

    public List<ProductCategory> getAllCategories() {
        return categoryRepository.findAll();
    }

    public List<ProductCategory> getActiveCategories() {
        return categoryRepository.findByActiveTrue();
    }

    public ProductCategory getCategoryById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Category not found with ID: " + id
                ));
    }

    public ProductCategory createCategory(ProductCategory category) {

        String name = category.getName().trim();

        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A category with this name already exists"
            );
        }

        category.setName(name);

        ProductCategory saved = categoryRepository.save(category);

        activityLogService.logActivity(
                "CREATE",
                "PRODUCT_CATEGORY",
                saved.getId(),
                "Created product category: " + saved.getName()
        );

        return saved;
    }

    public ProductCategory updateCategory(
            Long id,
            ProductCategory updatedCategory) {

        ProductCategory existingCategory = getCategoryById(id);

        String name = updatedCategory.getName().trim();

        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another category already uses this name"
            );
        }

        existingCategory.setName(name);
        existingCategory.setDescription(updatedCategory.getDescription());
        existingCategory.setActive(updatedCategory.getActive());

        ProductCategory saved = categoryRepository.save(existingCategory);

        activityLogService.logActivity(
                "UPDATE",
                "PRODUCT_CATEGORY",
                saved.getId(),
                "Updated product category: " + saved.getName()
        );

        return saved;
    }

    public void deleteCategory(Long id) {

        ProductCategory category = getCategoryById(id);

        if (productRepository.existsByCategoryId(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This category contains products. Deactivate it instead of deleting."
            );
        }

        categoryRepository.delete(category);

        activityLogService.logActivity(
                "DELETE",
                "PRODUCT_CATEGORY",
                id,
                "Deleted product category: " + category.getName()
        );
    }
}
