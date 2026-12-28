package com.ecommerce.product;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ecommerce.product.config.RedisCacheConfig;
import com.ecommerce.product.entity.Product;
import com.ecommerce.product.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.cache.type=simple",
        "spring.datasource.url=jdbc:h2:mem:product_cache_ss12_ex1;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.db.simulated-delay-ms=150"
})
@AutoConfigureMockMvc
class ProductCacheTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CacheManager cacheManager;

    @SpyBean
    private ProductRepository productRepository;

    @BeforeEach
    void setUp() {
        if (cacheManager.getCache("products") != null) {
            cacheManager.getCache("products").clear();
        }
        clearInvocations(productRepository);
    }

    @Test
    void cachesProductDetailAndEvictsOnAdminUpdate() throws Exception {
        // Lần 1: Đọc DB (~150-200ms)
        MvcResult first = mockMvc.perform(get("/api/v1/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("iPhone 16 Pro Max 256GB"))
                .andReturn();
        long firstMs = Long.parseLong(first.getResponse().getHeader("X-Response-Time-Ms"));
        assertThat(firstMs).isGreaterThanOrEqualTo(140L);

        // Lần 2: Đọc từ Cache (< 20ms, không truy vấn DB)
        MvcResult second = mockMvc.perform(get("/api/v1/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("iPhone 16 Pro Max 256GB"))
                .andReturn();
        long secondMs = Long.parseLong(second.getResponse().getHeader("X-Response-Time-Ms"));
        assertThat(secondMs).isLessThan(50L);
        verify(productRepository, times(1)).findById(1L);

        // Admin cập nhật -> @CacheEvict xóa cache
        Product update = new Product(null, "iPhone 16 Pro Max (New)", "Giảm giá đặc biệt",
                "https://cdn.example.com/images/iphone-16-new.jpg", new BigDecimal("31990000"), 45, null);
        mockMvc.perform(put("/api/v1/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(31990000));
        assertThat(cacheManager.getCache("products").get(1L)).isNull();

        // Truy vấn lại -> đọc DB giá mới
        mockMvc.perform(get("/api/v1/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("iPhone 16 Pro Max (New)"))
                .andExpect(jsonPath("$.price").value(31990000));
    }

    @Test
    void productsCacheUses30MinuteTtl() {
        RedisCacheConfig config = new RedisCacheConfig();
        RedisCacheConfiguration redisConfig = config.createProductsCacheConfiguration();

        assertThat(redisConfig.getTtl()).isEqualTo(Duration.ofMinutes(30));
        assertThat(redisConfig.getKeyPrefixFor("products")).isEqualTo("products::");
    }
}
