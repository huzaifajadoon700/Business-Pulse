
package com.businesspulse.demo.service;

import com.businesspulse.demo.entity.ProductCategory;
import com.businesspulse.demo.repository.ProductCategoryRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class ProductCategoryService {

    private final ProductCategoryRepository categoryRepository;

    public ProductCategoryService(
            ProductCategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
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

        return categoryRepository.save(category);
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

        return categoryRepository.save(existingCategory);
    }

    public void deleteCategory(Long id) {
        ProductCategory category = getCategoryById(id);
        categoryRepository.delete(category);
    }
}
