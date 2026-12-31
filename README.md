# Multi-vendor E-commerce Backend

Backend Spring Boot duy nhất theo kiến trúc modular monolith. Các module nghiệp vụ sẽ cùng chạy trong một ứng dụng và dùng chung MySQL database `ecommerce`.

## Nền tảng

- Java 21 và Maven
- Spring Boot 3.5.16
- MySQL 8.4
- Flyway quản lý migration
- Redis 7.4 là tùy chọn, bật qua Docker Compose profile `cache`
- Spring Security bảo vệ API bằng access token JWT; các route auth và health/info được mở công khai. Tài khoản đăng nhập cần xác thực email.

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

Các module nghiệp vụ trên có `model` và `repository` ánh xạ các bảng trong migration V1. ID tham chiếu giữa các module được lưu dưới dạng UUID. Các package `controller`, `service`, `dto`, `mapper`, `exception` và `config` là vị trí dành cho các lớp sẽ được bổ sung khi triển khai từng chức năng.

### Auth API

Auth API cung cấp đăng ký, đăng nhập, refresh/logout, xác thực email, đặt lại mật khẩu, quản lý phiên, role và permission tại `/api/v1/auth/*`. Password dùng BCrypt; access token JWT mặc định sống 15 phút; refresh token được xoay vòng và lưu hash. Migration V3 tạo bảng token xác thực email và đặt lại mật khẩu. Migration V4 seed `CUSTOMER`, `SELLER`, `ADMIN` và gán `CUSTOMER` cho user hiện có; user đăng ký mới cũng nhận role `CUSTOMER`.

API quản trị role/permission yêu cầu `ROLE_ADMIN`. Để tạo admin đầu tiên, đăng ký và xác thực email, sau đó gán role bằng SQL (thay email tương ứng):

```sql
INSERT IGNORE INTO auth_user_roles (user_id, role_id)
SELECT u.id, r.id FROM auth_users u JOIN auth_roles r ON r.code = 'ADMIN'
WHERE u.email = 'admin@example.com';
```

SMTP dùng `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_SMTP_AUTH` và `MAIL_SMTP_STARTTLS`. Đặt `APP_PUBLIC_URL` thành origin frontend để tạo liên kết email. Nếu SMTP chưa cấu hình, đăng ký và yêu cầu quên mật khẩu cho tài khoản tồn tại trả `503 EMAIL_DELIVERY_UNAVAILABLE`. Đặt `AUTH_JWT_SECRET` thành chuỗi ngẫu nhiên ít nhất 32 byte; TTL mặc định là `AUTH_ACCESS_TOKEN_TTL=PT15M` và `AUTH_REFRESH_TOKEN_TTL=P30D`.

Chạy `mvn test` để kiểm tra mapping entity với migration.

## Thiết kế API

Xem [Quy ước API v1](docs/api-design.md) để biết định dạng response, phân trang, xử lý lỗi, các endpoint dự kiến và cách tích hợp idempotency.
