package com.ecommerce.product.config;

import com.ecommerce.product.entity.Product;
import com.ecommerce.product.repository.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private final ProductRepository productRepository;

    public DataInitializer(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public void run(String... args) {
        if (productRepository.count() == 0) {
            LocalDateTime now = LocalDateTime.now();
            productRepository.saveAll(List.of(
                    new Product(null, "iPhone 16 Pro Max 256GB", "Màn hình Super Retina XDR 6.9 inch, chip A18 Pro",
                            "https://cdn.example.com/images/iphone-16-pro-max.jpg", new BigDecimal("34990000"), 50, now),
                    new Product(null, "MacBook Air M3 13-inch", "Siêu mỏng nhẹ, RAM 16GB, SSD 512GB",
                            "https://cdn.example.com/images/macbook-air-m3.jpg", new BigDecimal("31990000"), 30, now),
                    new Product(null, "Tai nghe Sony WH-1000XM5", "Chống ồn chủ động hàng đầu, pin 30 giờ",
                            "https://cdn.example.com/images/sony-xm5.jpg", new BigDecimal("7990000"), 120, now)
            ));
        }
    }
}
