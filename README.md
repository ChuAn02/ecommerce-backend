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

Flyway đọc migration từ `src/main/resources/db/migration`. Migration đầu tạo các bảng auth, user, seller, product, cart, order, inventory, payment, promotion và notification với tiền tố theo module. DDL tự sinh của Hibernate được tắt (`ddl-auto: validate`) để schema được quản lý bằng migration.

## Cấu trúc mã nguồn

`com.example.ecommerce` là package gốc. Đã tạo package cho các module `auth`, `user`, `seller`, `product`, `cart`, `inventory`, `order`, `payment`, `promotion` và `notification`. Mỗi module dùng các package `controller`, `service`, `repository`, `model`, `dto`, `mapper`, `exception` và `config`.

Mỗi module đã có model và repository interface khởi đầu. Các package controller, service, DTO, mapper và exception đang là khung; thêm class xử lý nghiệp vụ vào đó theo từng giai đoạn. Cấu hình dùng chung như Spring Security nằm trong package gốc `config`.
