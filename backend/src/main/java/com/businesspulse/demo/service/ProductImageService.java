package com.businesspulse.demo.service;

import com.businesspulse.demo.entity.Product;
import com.businesspulse.demo.entity.ProductImage;
import com.businesspulse.demo.repository.ProductImageRepository;
import com.businesspulse.demo.repository.ProductRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;

@Service
public class ProductImageService {

    private static final int MAX_BYTES = 2 * 1024 * 1024;
    private static final int MAX_SIDE = 6000;

    private final ProductImageRepository imageRepository;
    private final ProductRepository productRepository;
    private final ActivityLogService activityLogService;

    public ProductImageService(
            ProductImageRepository imageRepository,
            ProductRepository productRepository,
            ActivityLogService activityLogService) {
        this.imageRepository = imageRepository;
        this.productRepository = productRepository;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public ProductImage getImage(Long productId) {
        return imageRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "This product has no picture"));
    }

    // Adds the picture, or replaces the existing one
    @Transactional
    public Product saveImage(Long productId, MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw badRequest("Please choose a picture");
        }

        if (file.getSize() > MAX_BYTES) {
            throw badRequest("The picture must be 2 MB or smaller");
        }

        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException exception) {
            throw badRequest("The picture could not be read");
        }

        String contentType = detectType(data);

        Product product = lockProduct(productId);

        imageRepository.save(new ProductImage(productId, contentType, data));

        product.setImageVersion(System.currentTimeMillis());
        Product saved = productRepository.save(product);

        activityLogService.logActivity(
                "UPDATE",
                "PRODUCT",
                productId,
                "Saved picture for product: " + product.getName());

        return saved;
    }

    @Transactional
    public void deleteImage(Long productId) {

        Product product = lockProduct(productId);

        if (product.getImageVersion() == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "This product has no picture");
        }

        imageRepository.deleteById(productId);

        product.setImageVersion(null);
        productRepository.save(product);

        activityLogService.logActivity(
                "UPDATE",
                "PRODUCT",
                productId,
                "Removed picture from product: " + product.getName());
    }

    // Locked, so saving the picture cannot overwrite a stock change
    private Product lockProduct(Long productId) {
        return productRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found with ID: " + productId));
    }

    // The type comes from the file content. Names and headers can be faked.
    private String detectType(byte[] data) {

        if (isWebp(data)) {
            return "image/webp";
        }

        try (ImageInputStream input = ImageIO.createImageInputStream(
                new ByteArrayInputStream(data))) {

            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);

            if (readers.hasNext()) {
                ImageReader reader = readers.next();
                try {
                    reader.setInput(input);
                    String format = reader.getFormatName().toLowerCase();

                    if (format.equals("jpeg") || format.equals("png")) {
                        if (reader.getWidth(0) > MAX_SIDE
                                || reader.getHeight(0) > MAX_SIDE) {
                            throw badRequest("The picture must be at most "
                                    + MAX_SIDE + " pixels wide and tall");
                        }
                        return "image/" + format;
                    }
                } finally {
                    reader.dispose();
                }
            }

        } catch (IOException exception) {
            throw badRequest("The picture is damaged or incomplete");
        }

        throw badRequest("Only JPG, PNG and WEBP pictures are allowed");
    }

    private boolean isWebp(byte[] data) {
        return data.length > 16
                && "RIFF".equals(new String(
                        data, 0, 4, StandardCharsets.US_ASCII))
                && "WEBPVP8".equals(new String(
                        data, 8, 7, StandardCharsets.US_ASCII));
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
