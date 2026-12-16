# NoAdsNoWorries • Android 0.1.0

Trình xem video độc lập, giao diện tiếng Việt. Bản thử nghiệm dành cho Android 8.0 trở lên. Ứng dụng không cần đăng nhập, VPN, root, máy chủ riêng hay thay đổi modem. Không sửa ứng dụng YouTube chính thức và không lọc mạng cho ứng dụng khác.

## Cách dùng

1. Mở ứng dụng, nhập từ khóa hoặc dán liên kết video YouTube rồi nhấn **Mở**. Cũng có thể chọn **Chia sẻ → NoAdsNoWorries** từ YouTube.
2. Chạm vào kết quả. Xoay ngang để xem rộng. Chọn độ phân giải nếu có nhiều lựa chọn. Nếu không phát được, chọn **Thử lại** hoặc **Mở bên ngoài**. Khi mở ngoài, ứng dụng đích quyết định việc hiển thị quảng cáo.
3. Bấm **Lưu video** để giữ liên kết và vị trí xem trên máy. Không tải tệp video. Bấm **Bỏ** trong mục **Đã lưu** để xóa.
4. Bật **Cài đặt → SponsorBlock** nếu muốn tự tua qua phần tài trợ đã được cộng đồng đánh dấu. Tính năng này độc lập với quảng cáo được nền tảng phân phối.

## Quyền riêng tư và phạm vi

Ứng dụng chỉ khai báo quyền Internet trong manifest chính. Thư viện phụ thuộc có thể bổ sung quyền kiểm tra mạng. Tìm kiếm, hình thu nhỏ và video được tải trực tiếp từ nhà cung cấp. SponsorBlock mặc định tắt. Khi bật, ứng dụng gửi mã video đến sponsor.ajay.app. Không cần cung cấp mật khẩu, cookie hay chứng chỉ. Dữ liệu lưu cục bộ không đồng bộ với tài khoản Google.

Nguồn phát phụ thuộc vào NewPipeExtractor và dịch vụ bên ngoài. Video yêu cầu đăng nhập, hạn chế khu vực, một số luồng trực tiếp hoặc định dạng đặc biệt có thể không mở được. Bản thử nghiệm chưa có chức năng chạy nền, cửa sổ nổi, tải ngoại tuyến, lọc DNS hệ thống hay đồng bộ kênh. Ứng dụng tạm dừng khi ra nền. Không cam kết loại bỏ toàn bộ quảng cáo.

## Biên dịch

Dùng JDK 17, Android SDK Platform 35, Build Tools 35.0.0 và kết nối tới Google Maven, Maven Central, JitPack. Đặt ANDROID_HOME trỏ tới SDK hoặc mở thư mục bằng Android Studio. Chạy ở thư mục chứa settings.gradle.

```sh
./gradlew testDebugUnitTest assembleDebug
```

Trên Windows dùng gradlew.bat. APK thử nghiệm ở app/build/outputs/apk/debug/app-debug.apk. Bản cài do bạn tự build có khóa ký khác bản thử nghiệm được gửi kèm. Nếu chữ ký khác, Android yêu cầu gỡ bản cũ trước và dữ liệu của ứng dụng sẽ mất. Không dùng khóa debug để phát hành sản phẩm.

## Thành phần

- MainActivity.kt quản lý giao diện Compose, tìm kiếm, chia sẻ, lưu liên kết trên máy.
- Rules.kt kiểm tra liên kết và xác định vị trí kết thúc đoạn tài trợ. Bộ kiểm thử ở RulesTest.kt.
- VideoSource.kt cô lập NewPipeExtractor, OkHttp và API SponsorBlock.
- Watch.kt dùng Media3 để phát luồng có sẵn âm thanh, ghép luồng âm thanh riêng hoặc phát HLS.

## Giấy phép và mã nguồn

NoAdsNoWorries được cung cấp theo GNU GPL v3. Xem LICENSE. Bản thử nghiệm không liên kết với YouTube, Google hay TeamNewPipe.

- NewPipeExtractor v0.27.1, TeamNewPipe, GPL v3 trở lên. https://github.com/TeamNewPipe/NewPipeExtractor/tree/v0.27.1
- AndroidX Compose và Media3, Apache 2.0. https://android.googlesource.com/platform/frameworks/support/ và https://github.com/androidx/media
- OkHttp 4.12.0, Apache 2.0. https://github.com/square/okhttp
- Coil 2.7.0, Apache 2.0. https://github.com/coil-kt/coil
- API SponsorBlock. https://sponsor.ajay.app/
