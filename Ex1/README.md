# Bài tập 1 (SS12): Tối ưu hóa hiển thị sản phẩm với Redis Cache

## Nội dung chính
- Dịch vụ `product-service` (port `8081`) áp dụng **Cache-aside pattern** với Spring Cache + Redis lưu thông tin sản phẩm theo `product_id` (`@Cacheable(value = "products", key = "#productId")`).
- Cấu hình **Redis JSON Serialization** (`GenericJackson2JsonRedisSerializer` hỗ trợ `LocalDateTime`) và **TTL = 30 phút** (`Duration.ofMinutes(30)` / `1800000ms`).
- Tự động xóa cache (`@CacheEvict(value = "products", key = "#productId")`) khi quản trị viên cập nhật thông tin sản phẩm qua `PUT /api/v1/products/{productId}`.
- Có cấu hình `app.db.simulated-delay-ms=180` để minh họa trực quan độ trễ đọc DB (~200ms ở lần đầu) so với đọc Redis (<10ms ở các lần sau).

## Cách chạy và kiểm tra
1. Khởi động Redis và PostgreSQL:
   ```bash
   docker compose up -d
   ```
2. Khởi động `product-service`:
   ```bash
   cd product-service
   mvn spring-boot:run
   ```
3. Kiểm tra tốc độ và cache eviction:
   - **Lần 1** (đọc DB ~200ms, có SQL log):
     ```bash
     curl -i http://localhost:8081/api/v1/products/1
     ```
   - **Lần 2** (đọc Redis <10ms, không có SQL log):
     ```bash
     curl -i http://localhost:8081/api/v1/products/1
     ```
   - Kiểm tra TTL trong Redis (~1800 giây):
     ```bash
     docker exec -it ss12-ex1-redis redis-cli TTL "products::1"
     ```
   - **Quản trị viên cập nhật sản phẩm** (`@CacheEvict` xóa `products::1`):
     ```bash
     curl -X PUT http://localhost:8081/api/v1/products/1 \
       -H "Content-Type: application/json" \
       -d '{"name":"iPhone 16 Pro Max 256GB","description":"Phiên bản mới giảm giá","imageUrl":"https://cdn.example.com/iphone16.jpg","price":31990000,"stock":50}'
     ```
   - Gọi lại `GET /api/v1/products/1` -> nạp lại dữ liệu mới nhất từ DB vào Redis.
