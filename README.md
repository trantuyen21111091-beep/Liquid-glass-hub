# Liquid Glass Hub

App Android (Java + WebView, giao diện HTML/CSS/JS). Màn hình chính là lưới icon kính mờ: Facebook, YouTube, TikTok, ChatGPT, Claude. Bấm icon để mở bản web của app trong WebView toàn màn hình, app tự chèn CSS Liquid Glass (nền ngọc trai xanh băng, ánh sáng kính trôi, bong bóng chat bo tròn mờ). Nút Home nổi để về màn hình chính. Nút Back của máy: lùi trang, hết lịch sử thì về Home.

## Lấy file APK

**Cách 1: GitHub Actions (không cần cài gì)**
1. Tạo repo GitHub, đẩy cả thư mục này lên nhánh `main`.
2. Vào tab **Actions → Build APK** (tự chạy khi push, hoặc bấm *Run workflow*).
3. Chạy xong, tải artifact **LiquidGlassHub-apk**, giải nén ra `app-debug.apk`.

**Cách 2: Android Studio**
Mở thư mục này, chọn *Build → Build APK(s)*. File ở `app/build/outputs/apk/debug/app-debug.apk`.

**Cách 3: dòng lệnh** (máy đã có Android SDK, JDK 17, Gradle 8.7+): `gradle assembleDebug`.

APK này ký bằng debug key nên cài được ngay. Trên máy cần bật "Cài ứng dụng không rõ nguồn gốc" cho app dùng để mở file.

## Chỉnh sửa

- Giao diện màn hình chính: `app/src/main/assets/index.html`, `hub.css`, `hub.js`.
- CSS chèn lên các trang web: `app/src/main/assets/glass.css`. Selector bong bóng chat chỉ là "best effort", web đổi class thì sửa ở đây.
- Thêm/sửa app và độ đậm lớp kính: mảng `SITES` trong `MainActivity.java` và mảng `APPS` trong `hub.js`.
- Dùng logo riêng: bỏ PNG vuông vào `app/src/main/assets/icons/<key>.png` (`facebook`, `youtube`, `tiktok`, `chatgpt`, `claude`), app tự dùng thay chữ cái.

## Lưu ý

- Google chặn đăng nhập bằng tài khoản Google trong WebView, nên đăng nhập YouTube (và nút "Tiếp tục với Google" của ChatGPT/Claude) có thể bị từ chối. Đăng nhập bằng email/mật khẩu hoặc mã gửi qua email thì ổn.
- Facebook, TikTok có thể hiện CAPTCHA hoặc yêu cầu xác minh khi dùng WebView.
- Icon trên màn hình chính là chữ viết tắt trên nền kính, không dùng logo chính thức của các hãng.
