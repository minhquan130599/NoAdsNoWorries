# NoAdsNoWorries: đối chiếu và lộ trình

Tên chính thức là **NoAdsNoWorries**. VietBlock là tên từng được đề xuất và không dùng cho repo, ứng dụng hoặc mã gói.

| Hạng mục | Quyết định |
| --- | --- |
| Android, lõi video, trình phát | Giữ Kotlin + Jetpack Compose, NewPipeExtractor và Media3 ExoPlayer đã có; không đổi lõi phát trong đợt tích hợp này. |
| SponsorBlock | Giữ tùy chọn hiện có, tắt mặc định; chỉ bỏ qua đoạn tài trợ có dữ liệu cộng đồng, không đồng nghĩa chặn quảng cáo YouTube. |
| Android DNS | Thử hướng dẫn Private DNS qua Cài đặt hệ thống (Android 9 trở lên) trước. Không tự đổi DNS, không chạy VPN, không can thiệp HTTPS. Chỉ làm VpnService DNS-only riêng khi thật sự cần bộ lọc tùy chỉnh, và sau khi kiểm tra chuyển Wi-Fi ↔ di động, IPv4/IPv6, xung đột VPN, tắt nhanh và khôi phục mạng. |
| PC | Extension Chromium riêng, TypeScript + WXT + Manifest V3. Ưu tiên quyền tối thiểu, bộ lọc tài nguyên/tên miền bên thứ ba và khả năng tắt khi web lỗi. Không quảng cáo là chặn quảng cáo bên trong video YouTube. |
| Modem FPT | Thử AdGuard Public DNS nếu thiết bị đang cấp DHCP/DNS hỗ trợ. Xác định đúng model/firmware và vai trò router trước; không đổi PPPoE, reset modem hay mua thiết bị chỉ để làm MVP. |
| Android TV | SmartTube là lựa chọn bên ngoài, tách khỏi APK NoAdsNoWorries. Không cài hoặc phân phối cùng ứng dụng. Kiểm tra xuất xứ, phiên bản và chữ ký trước khi thử. |
| Dữ liệu Android | Hiện dùng SharedPreferences. Ưu tiên sao lưu/khôi phục do người dùng chọn tệp và kiểm tra cài đè. Sau đó dịch từng phần: DataStore cho cài đặt; Room cho video lưu, playlist và lịch sử. Không đọc dữ liệu của app có mã gói khác. |
| Cập nhật | Giữ APK Preview cùng mã gói và khóa ký, chọn đúng kênh GitHub Releases. CI dùng để build và kiểm thử; bộ cài thử phát cho người dùng phải có đúng chữ ký Preview. Không tự đăng Release. |
| iOS | Giữ SwiftUI + WebKit ở nhánh riêng. Thử cài/chạy trên iPhone thật trước khi lên TestFlight, nếu có quyền Apple Developer. Không hứa tính năng phát nền, PiP hay lọc như Android. |
| Vận hành | Không cần máy chủ riêng hay PC mở thường trực cho các tính năng đã chọn. Mục tiêu 0đ/tháng là chi phí tăng thêm cho MVP, không tính Internet hiện có, phần cứng mới, gói trả phí bên thứ ba hay tài khoản Apple Developer. |

## Tiêu chí phát hành

1. **Android:** xác nhận cài đè từ v1.5.1 Preview với cùng mã gói và chữ ký; không gỡ bản cũ. Kiểm tra giữ playlist, lịch sử và vị trí phát; thử cập nhật từ bản Preview đã có kênh mới sang một bản Preview kế tiếp có chữ ký hợp lệ. v1.5.1 cần cài APK mới thủ công lần đầu.
2. **Phát thực tế:** thử video công khai trên Android thật với Wi-Fi và dữ liệu di động. Tách kết quả cài, khởi chạy, phát âm thanh/hình ảnh, cử chỉ, mini player và PiP. Quy trình build và kiểm thử tự động không thay cho ca thiết bị thật.
3. **Extension:** mở và tắt bộ lọc trên Chrome/Edge, kiểm tra yêu cầu DNS/HTTP ở trang kiểm thử có kiểm soát, hồi quy đăng nhập và xem video trên vài trang thường dùng. Chỉ phân phối bản unpacked để thử khi chưa duyệt Chrome Web Store.
4. **Modem/TV:** xác nhận đúng mẫu phần cứng, có đường quay lại. Trước khi thay DNS toàn mạng, thử một thiết bị riêng, kiểm tra IPv4/IPv6 và các ứng dụng thiết yếu. Dùng đúng nguồn TV chính thức; kiểm tra chữ ký khi cập nhật.

## Nguồn đối chiếu

- [Android: DNS riêng tư](https://support.google.com/android/answer/9654714)
- [Android: VpnService](https://developer.android.com/develop/connectivity/vpn)
- [Chrome: declarativeNetRequest](https://developer.chrome.com/docs/extensions/reference/api/declarativeNetRequest)
- [GitHub: API Releases](https://docs.github.com/en/rest/releases/releases)
- [AdGuard Public DNS](https://adguard-dns.io/kb/public-dns/overview/)
- [Giới hạn của lọc theo tên miền](https://adguard-dns.io/en/blog/dns-content-blocking-at-scale.html)
- [FPT: cấu hình DNS](https://fpt.vn/tin-tuc/dns-mang-fpt-10853.html)
- [SmartTube: kho chính thức, thông báo bảo mật và Releases](https://github.com/yuliskov/SmartTube)
