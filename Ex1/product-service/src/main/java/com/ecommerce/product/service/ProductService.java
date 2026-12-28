package com.ecommerce.product.service;

import com.ecommerce.product.entity.Product;
import com.ecommerce.product.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductService.class);

    private final ProductRepository productRepository;
    private final long simulatedDbDelayMs;

    public ProductService(ProductRepository productRepository,
                          @Value("${app.db.simulated-delay-ms:180}") long simulatedDbDelayMs) {
        this.productRepository = productRepository;
        this.simulatedDbDelayMs = simulatedDbDelayMs;
    }

    @Cacheable(value = "products", key = "#productId")
    public Product getProductById(Long productId) {
        log.info("[Cache MISS] Đọc chi tiết sản phẩm product_id={} từ Database...", productId);
        simulateDbLatency();
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm product_id=" + productId));
    }

    @CacheEvict(value = "products", key = "#productId")
    public Product updateProduct(Long productId, Product payload) {
        Product existing = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm product_id=" + productId));

        if (payload.getName() != null) {
            existing.setName(payload.getName());
        }
        if (payload.getDescription() != null) {
            existing.setDescription(payload.getDescription());
        }
        if (payload.getImageUrl() != null) {
            existing.setImageUrl(payload.getImageUrl());
        }
        if (payload.getPrice() != null) {
            existing.setPrice(payload.getPrice());
        }
        if (payload.getStock() != null) {
            existing.setStock(payload.getStock());
        }
        existing.setUpdatedAt(LocalDateTime.now());

        Product saved = productRepository.save(existing);
        log.info("[Cache EVICT] Đã cập nhật sản phẩm product_id={} và tự động xóa cache products::{}",
                productId, productId);
        return saved;
    }

    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    private void simulateDbLatency() {
        if (simulatedDbDelayMs > 0) {
            try {
                Thread.sleep(simulatedDbDelayMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
