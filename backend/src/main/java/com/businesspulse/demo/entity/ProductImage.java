package com.businesspulse.demo.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// Kept apart from Product so product lists never load the picture bytes.
@Entity
@Table(name = "product_images")
public class ProductImage {

    @Id
    private Long productId;

    @Column(nullable = false, length = 50)
    private String contentType;

    @Column(nullable = false, length = 2 * 1024 * 1024)
    private byte[] data;

    public ProductImage() {
    }

    public ProductImage(Long productId, String contentType, byte[] data) {
        this.productId = productId;
        this.contentType = contentType;
        this.data = data;
    }

    public Long getProductId() {
        return productId;
    }

    public String getContentType() {
        return contentType;
    }

    public byte[] getData() {
        return data;
    }
}
