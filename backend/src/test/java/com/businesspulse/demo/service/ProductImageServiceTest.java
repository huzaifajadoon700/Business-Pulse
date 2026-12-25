package com.businesspulse.demo.service;

import com.businesspulse.demo.entity.Product;
import com.businesspulse.demo.entity.ProductImage;
import com.businesspulse.demo.repository.ProductImageRepository;
import com.businesspulse.demo.repository.ProductRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductImageServiceTest {

    @Mock
    private ProductImageRepository imageRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ActivityLogService activityLogService;

    @InjectMocks
    private ProductImageService imageService;

    private byte[] picture(String format, int width) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, 2, BufferedImage.TYPE_INT_RGB),
                format, output);
        return output.toByteArray();
    }

    // Name and header lie on purpose. Only the content decides.
    private MockMultipartFile file(byte[] data) {
        return new MockMultipartFile("file", "a.txt", "text/plain", data);
    }

    @Test
    void savesAPictureUsingItsRealType() throws IOException {
        Product product = new Product();
        when(productRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(product));
        when(productRepository.save(product)).thenReturn(product);

        imageService.saveImage(1L, file(picture("png", 2)));

        ArgumentCaptor<ProductImage> saved =
                ArgumentCaptor.forClass(ProductImage.class);
        verify(imageRepository).save(saved.capture());
        assertEquals("image/png", saved.getValue().getContentType());
        assertNotNull(product.getImageVersion());
    }

    @Test
    void rejectsWrongEmptyAndTooLargeFiles() throws IOException {
        for (byte[] data : new byte[][] {
                new byte[0],
                "<svg onload=alert(1)></svg>".getBytes(),
                picture("gif", 2),
                picture("png", 6001),
                new byte[2 * 1024 * 1024 + 1]}) {

            assertThrows(ResponseStatusException.class,
                    () -> imageService.saveImage(1L, file(data)));
        }
        verify(imageRepository, never()).save(any());
    }

    @Test
    void removingAMissingPictureFails() {
        when(productRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(new Product()));

        assertThrows(ResponseStatusException.class,
                () -> imageService.deleteImage(1L));
        verify(imageRepository, never()).deleteById(any());
    }
}
