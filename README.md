# SVMAIL Android Client (Kotlin + Jetpack Compose)

Ứng dụng Android quản lý thuê mail tạm thời và lấy mã OTP theo tài liệu API v1.0 tại `https://mail.zy.io.vn/api-docs.html`.

## Tính năng đã tích hợp
- **Lưu API Key (`X-API-Key`)** cục bộ trên máy, hỗ trợ ẩn/hiện key.
- **Chuyển đổi khu vực API**: Chọn nhanh giữa `https://mail.zy.io.vn/api` (Khách) và `https://mail.zy.io.vn/api-noibo` (Nội bộ), tự lưu lựa chọn.
- **Thuê mail mới (`POST /api/thue`)**: Hiển thị email, tên, domain, token và nút sao chép 1 chạm.
- **Thuê lại mail đã trả (`POST /api/thuelai`)**: Nhập token cũ hoặc chọn nhanh từ **Lịch sử token** (tự lưu tối đa 20 token gần nhất).
- **Đọc mail & lấy OTP (`POST /api/doc`)**: Làm nổi bật mã OTP kèm nút copy nhanh; hỗ trợ công tắc **tự động kiểm tra mỗi 5 giây**.
- **Trả mail (`POST /api/tra`)**: Có hộp thoại xác nhận trước khi trả.
- **Xử lý mã lỗi chuẩn API**: `400`, `401`, `403`, `429`, `503`.
- **Nút mở nhanh** trang kiểm tra hạn dùng key (`https://mail.zy.io.vn/`).

## Cách 1: Build APK tự động bằng GitHub Actions (Không cần cài Android Studio)
1. Giải nén file zip này.
2. Tạo một repository mới trên GitHub (chế độ Private càng tốt).
3. Tải toàn bộ thư mục dự án (bao gồm cả thư mục ẩn `.github/workflows/build-apk.yml`) lên repository đó.
4. Vào tab **Actions** trên GitHub → chọn workflow **Build SVMAIL APK** → bấm **Run workflow** (hoặc chờ tự chạy sau khi push).
5. Chờ khoảng 2–3 phút, khi build xong bấm vào run đó và tải file **`SVMAIL-debug-apk`** về máy, giải nén ra sẽ có file `app-debug.apk` để cài lên Android.

## Cách 2: Build bằng Android Studio trên máy tính
1. Giải nén file zip.
2. Mở **Android Studio** → **Open** → chọn thư mục `SVMAILClient`.
3. Chờ Gradle đồng bộ (Sync) xong (cần mạng để tải thư viện lần đầu).
4. Vào menu **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
5. File APK xuất ra tại: `app/build/outputs/apk/debug/app-debug.apk`.

## Yêu cầu cấu hình
- JDK 17
- Android SDK Platform 34 (`compileSdk = 34`, `minSdk = 24`)
- Gradle 8.7 / Android Gradle Plugin 8.5.0 / Kotlin 1.9.24
