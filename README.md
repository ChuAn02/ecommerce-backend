# Multi-vendor E-commerce Backend

Backend Spring Boot duy nhất theo kiến trúc modular monolith. Các module nghiệp vụ sẽ cùng chạy trong một ứng dụng và dùng chung MySQL database `ecommerce`.

## Nền tảng

- Java 21 và Maven
- Spring Boot 3.5.16
- MySQL 8.4
- Flyway quản lý migration
- Redis 7.4 là tùy chọn, bật qua Docker Compose profile `cache`
- Spring Security bảo vệ các route ở mức nền; JWT/RBAC sẽ được triển khai trong Auth module. Health/info được mở để kiểm tra hạ tầng.

Spring Boot 3.5.16 là bản mới nhất trong nhánh 3.5 theo tài liệu phát hành, nhưng đây là bản OSS cuối của nhánh. Khi bắt đầu dự án mới cần nhận cập nhật OSS, nên lập kế hoạch nâng lên nhánh Spring Boot đang được hỗ trợ trước khi triển khai production.

## Chạy bằng Docker Compose

1. Tạo file môi trường cục bộ:

   ```powershell
   Copy-Item .env.example .env
   ```

2. Đặt `MYSQL_ROOT_PASSWORD` trong `.env`, rồi chạy backend và MySQL. Backend kết nối MySQL bằng tài khoản `root`:

   ```powershell
   docker compose up --build
   ```

3. Nếu cần Redis:

   ```powershell
   docker compose --profile cache up --build
   ```

Kiểm tra ứng dụng tại `http://localhost:8080/actuator/health`. MySQL được lưu trong Docker volume `mysql_data`; Redis dùng volume `redis_data`.

## Chạy Spring Boot trực tiếp

Spring Boot tự đọc file `.env` ở thư mục dự án. Đặt `MYSQL_ROOT_PASSWORD` trong file đó, khởi động MySQL (và Redis nếu cần), rồi chạy:

```powershell
mvn spring-boot:run
```

## Swagger UI

Sau khi chạy ứng dụng, mở Swagger UI tại `http://localhost:8080/swagger-ui/index.html` khi dùng Docker Compose, hoặc `http://localhost:8081/swagger-ui/index.html` khi chạy Spring Boot trực tiếp. OpenAPI JSON có tại `/v3/api-docs`.

Các endpoint cần đăng nhập hỗ trợ JWT Bearer: chọn **Authorize** trong Swagger UI và nhập access token để gọi API.

Flyway đọc migration từ `src/main/resources/db/migration`. Migration đầu tạo các bảng auth, user, seller, product, cart, order, inventory, payment, promotion và notification với tiền tố theo module. DDL tự sinh của Hibernate được tắt (`ddl-auto: validate`) để schema được quản lý bằng migration.

## Cấu trúc mã nguồn

`com.example.ecommerce` là package gốc. Các module được nhóm theo nghiệp vụ:

| Module | Dữ liệu chính |
| --- | --- |
| `user` | Hồ sơ, địa chỉ |
| `seller` | Nhà bán hàng, cửa hàng, tài khoản ngân hàng |
| `product` | Danh mục, sản phẩm, biến thể, ảnh, thuộc tính |
| `cart` | Giỏ hàng, sản phẩm trong giỏ |
| `inventory` | Tồn kho, giữ hàng, biến động kho |
| `order` | Đơn tổng, đơn theo nhà bán hàng, chi tiết, lịch sử |
| `payment` | Thanh toán, giao dịch, sự kiện, hoàn tiền |
| `promotion` | Voucher, lượt sử dụng |
| `notification` | Thông báo, mẫu, outbox |

Các module nghiệp vụ trên có `model` và `repository` ánh xạ các bảng trong migration V1. ID tham chiếu giữa các module được lưu dưới dạng UUID. Các package `controller`, `service`, `dto`, `mapper`, `exception` và `config` là vị trí dành cho các lớp sẽ được bổ sung khi triển khai từng chức năng. Package `auth` hiện chỉ có namespace.

Chạy `mvn test` để kiểm tra mapping entity với migration.

## Thiết kế API

Xem [Quy ước API v1](docs/api-design.md) để biết định dạng response, phân trang, xử lý lỗi, các endpoint dự kiến và cách tích hợp idempotency.
