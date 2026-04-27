# Phần A - Báo cáo Thiết kế Kiến trúc

## 1. Thiết kế Cơ sở dữ liệu (ERD)

Để giải quyết bài toán quản lý mã giảm giá, hệ thống cần các thực thể (bảng) sau:

- **Bảng `users`**: Lưu trữ thông tin người dùng.
  - `id` (PK)
  - `username`

- **Bảng `vouchers`**: Lưu trữ thông tin về đợt khuyến mãi/mã giảm giá.
  - `id` (PK)
  - `code` (Unique, ví dụ: IPHONE_1K)
  - `quantity` (Số lượng mã giới hạn)
  - `status` (ACTIVE, INACTIVE)
  - `expiration_date` (Ngày hết hạn)
  - `version` (Trường dùng để xử lý Concurrency Control - Optimistic Locking)

- **Bảng `user_vouchers`**: Ghi nhận lịch sử người dùng áp dụng mã giảm giá.
  - `id` (PK)
  - `user_id` (FK tham chiếu `users`)
  - `voucher_id` (FK tham chiếu `vouchers`)
  - Ràng buộc: `UNIQUE(user_id, voucher_id)` để đảm bảo mỗi người chỉ dùng 1 mã 1 lần.

## 2. Chiến lược xử lý Concurrency (Race Condition)

### Tại sao lỗi "vượt quá số lượng" lại xảy ra?
Trong hệ thống đa luồng (Multi-threading), khi 10 người dùng cùng bấm "Áp dụng mã" tại một thời điểm, các luồng (thread) xử lý request sẽ đọc số lượng `quantity` của mã giảm giá gần như đồng thời (ví dụ đọc được `quantity = 1`). Sau đó, mỗi luồng đều thực hiện việc giảm số lượng đi 1 rồi lưu xuống DB, dẫn đến cả 10 người đều nhận được mã dù thực tế chỉ còn lại 1 mã.

### Giải pháp sử dụng: Optimistic Locking với `@Version`
Để giải quyết vấn đề trên, tôi chọn giải pháp **Optimistic Locking**:
- **Cơ chế**: Gắn thêm một trường `@Version` (version) vào entity `Voucher`. Khi mỗi luồng đọc dữ liệu lên, nó sẽ lấy kèm theo giá trị `version` hiện tại.
- Khi luồng cập nhật dữ liệu (`quantity = quantity - 1`), Hibernate sẽ tạo câu lệnh SQL dạng: 
  `UPDATE vouchers SET quantity = ?, version = version + 1 WHERE id = ? AND version = ?`
- **Kết quả**: Cùng lúc có 10 người thực thi câu UPDATE, thì luồng chạy nhanh nhất sẽ UPDATE thành công (vì version khớp) và version của dòng đó sẽ tăng lên 1 mức. Các luồng còn lại do version dưới DB đã bị luồng 1 thay đổi nên sẽ không khớp (UPDATE trả về 0 row affected). Lúc này, Spring/Hibernate sẽ throw ra ngoại lệ `OptimisticLockException` hoặc `ObjectOptimisticLockingFailureException`.
- Tại tầng Controller, chúng ta sử dụng `try-catch` để bắt lỗi này và thông báo "Mã giảm giá đã hết hoặc đang có nhiều người sử dụng, vui lòng thử lại hoặc mã đã hết!" cho người dùng.

*Tôi không chọn Pessimistic Locking vì ở môi trường web thương mại điện tử, số lượng request rất khổng lồ. Pessimistic Locking sẽ đẩy khóa DB ở mức độ Read/Write chặn nhau, dẫn đến timeout và giảm throughput của hệ thống.*
