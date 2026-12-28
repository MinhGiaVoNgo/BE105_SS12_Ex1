package com.ecommerce.product.controller;

import com.ecommerce.product.entity.Product;
import com.ecommerce.product.service.ProductService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private static final Logger log = LoggerFactory.getLogger(ProductController.class);

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/{productId}")
    public ResponseEntity<Product> getProductDetail(@PathVariable Long productId) {
        long startNanos = System.nanoTime();
        Product product = productService.getProductById(productId);
        long elapsedMs = (System.nanoTime() - startNanos) / 1_000_000;
        log.info("GET /api/v1/products/{} phản hồi trong {} ms", productId, elapsedMs);
        return ResponseEntity.ok()
                .header("X-Response-Time-Ms", String.valueOf(elapsedMs))
                .body(product);
    }

    @PutMapping("/{productId}")
    public ResponseEntity<Product> updateProduct(@PathVariable Long productId, @RequestBody Product payload) {
        return ResponseEntity.ok(productService.updateProduct(productId, payload));
    }

    @GetMapping
    public List<Product> listProducts() {
        return productService.getAllProducts();
    }
}
