package com.businesspulse.demo.controller;

import com.businesspulse.demo.entity.Product;
import com.businesspulse.demo.entity.ProductImage;
import com.businesspulse.demo.service.ProductImageService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

// Removing a picture is admin-only, like every DELETE (see SecurityConfig)
@RestController
@RequestMapping("/api/products/{id}/image")
@Tag(name = "Product Images", description = "Product picture APIs")
public class ProductImageController {

    private final ProductImageService imageService;

    public ProductImageController(ProductImageService imageService) {
        this.imageService = imageService;
    }

    @GetMapping
    @Operation(summary = "Get the picture of a product")
    public ResponseEntity<byte[]> getImage(@PathVariable Long id) {

        ProductImage image = imageService.getImage(id);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.getContentType()))
                .cacheControl(CacheControl.noCache().cachePrivate())
                .body(image.getData());
    }

    @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Add or replace the picture of a product")
    public Product saveImage(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) {

        return imageService.saveImage(id, file);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove the picture of a product")
    public void deleteImage(@PathVariable Long id) {
        imageService.deleteImage(id);
    }
}
