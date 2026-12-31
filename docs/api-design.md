# Quy ước API v1

## Giao thức và đường dẫn

- REST, JSON với `Content-Type: application/json` cho request và response có body.
- Tiền tố `/api/v1`, dùng `ApiPaths.V1` trong controller. Đường dẫn dùng danh từ số nhiều, ví dụ `/api/v1/products`.
- `GET` đọc dữ liệu, `POST` tạo tài nguyên hoặc bắt đầu thao tác, `PATCH` cập nhật một phần, `PUT` thay thế và `DELETE` xóa tài nguyên.
- ID dùng UUID. Thời gian dùng ISO 8601 UTC. Giá trị tiền dùng decimal và mã tiền tệ, mặc định của mô hình hiện tại là `VND`.
- Dùng `200` cho kết quả thông thường, `201` khi tạo tài nguyên, `202` khi đã tiếp nhận xử lý bất đồng bộ. Để giữ envelope, thao tác xóa trả `200` với `data` bằng `null`. Nếu dùng `204`, response không có body.

## Response

`ApiResponse<T>` cung cấp `success`, `code`, `message`, `data` và `timestamp`. Response thành công mặc định có mã `SUCCESS`.

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "Request successful",
  "data": { "id": "a2e19802-4243-44c2-aed7-8d1b96af4456" },
  "timestamp": "2026-12-29T10:00:00Z"
}
```

Lỗi nghiệp vụ dùng `ApiException` với HTTP status và mã ổn định để phía gọi xử lý.

```json
{
  "success": false,
  "code": "INSUFFICIENT_STOCK",
  "message": "Product is out of stock",
  "data": null,
  "timestamp": "2026-12-29T10:00:00Z"
}
```

| HTTP | Mã ví dụ | Trường hợp |
| --- | --- | --- |
| 400 | `BAD_REQUEST`, `VALIDATION_ERROR`, `INVALID_PAGINATION` | JSON sai, tham số thiếu hoặc không hợp lệ |
| 404 | `NOT_FOUND` | Không tìm thấy tài nguyên |
| 409 | `INSUFFICIENT_STOCK`, `IDEMPOTENCY_KEY_REUSED` | Xung đột trạng thái hoặc khóa đã dùng cho nội dung khác |
| 405 | `METHOD_NOT_ALLOWED` | Phương thức HTTP không được hỗ trợ |
| 415 | `UNSUPPORTED_MEDIA_TYPE` | Kiểu nội dung không được hỗ trợ |
| 500 | `INTERNAL_ERROR` | Lỗi ngoài dự kiến |

`GlobalExceptionHandler` chuyển lỗi Spring MVC và lỗi nghiệp vụ sang envelope. Dùng `@Valid` trên `@RequestBody` và các annotation Jakarta Validation trên DTO. Lỗi 500 trả thông báo chung.

## Phân trang

Tham số `page` bắt đầu từ 0, mặc định 0. `size` mặc định 20 và nhận giá trị từ 1 đến 100. Controller gọi `PageParameters.of(page, size)` và chuyển `Page<T>` sang `PageResponse.from(pageResult)`.

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "Request successful",
  "data": {
    "content": [],
    "page": 0,
    "size": 20,
    "totalElements": 0,
    "totalPages": 0
  },
  "timestamp": "2026-12-29T10:00:00Z"
}
```

Controller có thể bổ sung bộ lọc và sắp xếp theo từng tài nguyên. Nên dùng thứ tự ổn định có ID làm tiêu chí phụ khi phân trang.

## Hợp đồng endpoint dự kiến

Các đường dẫn dưới đây là thiết kế cho các module. Controller và service nghiệp vụ tương ứng sẽ được triển khai theo từng chức năng.

| Phương thức | Đường dẫn | Chức năng |
| --- | --- | --- |
| GET | `/api/v1/products` | Danh sách sản phẩm có phân trang |
| GET | `/api/v1/products/{id}` | Chi tiết sản phẩm |
| GET | `/api/v1/categories` | Danh mục |
| GET | `/api/v1/cart` | Giỏ hàng hiện tại |
| POST | `/api/v1/cart/items` | Thêm biến thể vào giỏ |
| PATCH | `/api/v1/cart/items/{id}` | Cập nhật số lượng |
| DELETE | `/api/v1/cart/items/{id}` | Xóa dòng giỏ hàng |
| POST | `/api/v1/checkout` | Tạo đơn từ giỏ hàng |
| GET | `/api/v1/orders` | Danh sách đơn có phân trang |
| GET | `/api/v1/orders/{id}` | Chi tiết đơn |
| POST | `/api/v1/payments` | Khởi tạo thanh toán |
| GET | `/api/v1/payments/{id}` | Trạng thái thanh toán |

DTO khởi đầu `CheckoutRequest` nhận `shippingAddressId` và `voucherCode` tùy chọn. `CreatePaymentRequest` nhận `orderId` và `paymentMethod`. Danh sách phương thức được hỗ trợ sẽ do service thanh toán xác định.

## Idempotency cho checkout và payment

Hai thao tác `POST` nhận header `Idempotency-Key`. Phía gọi tạo một khóa cho mỗi thao tác và dùng lại khóa đó khi thử lại cùng nội dung. Khóa dài 1–128 ký tự ASCII gồm chữ, số, dấu chấm, gạch dưới, dấu hai chấm hoặc gạch ngang.

- Khóa được phân biệt theo người thực hiện, loại thao tác và giá trị khóa. Cùng khóa và nội dung trả lại HTTP status và body đã lưu, bao gồm timestamp ban đầu.
- Cùng khóa nhưng nội dung khác trả `409 IDEMPOTENCY_KEY_REUSED`.
- `IdempotencyService.execute` lưu kết quả thành công cùng transaction với các thay đổi trong database. Lỗi làm transaction rollback nên có thể thử lại.
- Truyền toàn bộ dữ liệu ảnh hưởng đến thao tác vào đối số `request`, kể cả path/query nếu có. Tham số `responseType` phải khớp DTO dữ liệu được trả khi phát lại.
- Migration V2 lưu khóa và kết quả trong `api_idempotency_requests`. Chưa có cơ chế xóa tự động. Cần xác định thời hạn lưu trước khi triển khai production.

Ví dụ tích hợp trong controller sau khi có service nghiệp vụ và DTO phản hồi.

```java
@PostMapping(ApiPaths.V1 + "/checkout")
ResponseEntity<ApiResponse<CheckoutResponse>> checkout(
        @RequestHeader("Idempotency-Key") String key,
        @Valid @RequestBody CheckoutRequest request) {
    UUID actorId = currentCustomerId();
    return idempotencyService.execute(actorId, IdempotencyOperation.CHECKOUT, key,
            request, CheckoutResponse.class,
            () -> new IdempotentResult<>(201, ApiResponse.success(checkoutService.create(actorId, request))))
            .toResponseEntity();
}
```

Gọi service qua Spring bean để `@Transactional` có hiệu lực. Công việc trong callback cần tham gia cùng transaction và dùng cùng datasource. Với cổng thanh toán bên ngoài, cần thiết kế riêng việc gửi yêu cầu và đối soát theo khả năng idempotency của nhà cung cấp. Transaction MySQL không hoàn tác được giao dịch đã gửi ra ngoài. Các cột khóa hiện có trong `order_orders` và `payment_attempts` có ràng buộc duy nhất toàn bảng, nên không ghi trực tiếp khóa phía gọi nếu có thể trùng giữa người dùng.
