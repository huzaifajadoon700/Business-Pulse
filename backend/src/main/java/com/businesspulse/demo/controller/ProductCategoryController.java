
package com.businesspulse.demo.controller;

import com.businesspulse.demo.entity.ProductCategory;
import com.businesspulse.demo.service.ProductCategoryService;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/product-categories")
@Tag(
        name = "Product Categories",
        description = "Product category management APIs"
)
public class ProductCategoryController {

    private final ProductCategoryService categoryService;

    public ProductCategoryController(
            ProductCategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    @Operation(summary = "Get all product categories")
    public List<ProductCategory> getAllCategories() {
        return categoryService.getAllCategories();
    }

    @GetMapping("/active")
    @Operation(summary = "Get active product categories")
    public List<ProductCategory> getActiveCategories() {
        return categoryService.getActiveCategories();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get category by ID")
    public ProductCategory getCategoryById(@PathVariable Long id) {
        return categoryService.getCategoryById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create product category")
    public ProductCategory createCategory(
            @Valid @RequestBody ProductCategory category) {
        return categoryService.createCategory(category);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update product category")
    public ProductCategory updateCategory(
            @PathVariable Long id,
            @Valid @RequestBody ProductCategory category) {
        return categoryService.updateCategory(id, category);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete product category")
    public void deleteCategory(@PathVariable Long id) {
        categoryService.deleteCategory(id);
    }
}
