# Bộ lọc DNS trên Android

Trong **Cài đặt → Lọc tên miền bằng DNS**, Android 9+ có hướng dẫn mở DNS riêng tư của hệ thống và nút sao chép `dns.adguard-dns.com`. Người dùng phải tự nhập địa chỉ trong Cài đặt Android và bấm Lưu. Không thay đổi tự động, không có dịch vụ chạy nền, không lưu truy vấn, không thêm VPN hoặc quyền hệ thống. Android 8 vẫn chạy ứng dụng nhưng không có tính năng DNS riêng tư này.

- Khi người dùng cài đặt, hệ thống Android dùng DNS-over-TLS tới máy chủ AdGuard công cộng. Người vận hành DNS là AdGuard, không phải NoAdsNoWorries. Đây là cấu hình toàn thiết bị, không chỉ trình phát.
- Lọc DNS chỉ theo tên miền. Không lọc quảng cáo cùng tên miền nội dung như quảng cáo xen trong video YouTube. App sử dụng DNS riêng hoặc VPN có thể có hành vi khác. Không báo đã bật hay xác minh kết nối tự động.
- Ghi lại lựa chọn DNS hiện tại trước khi đổi. Nếu không truy cập được mạng hoặc cần hoàn tác, trả lại lựa chọn đó trong Cài đặt Android.
- Kiểm thử trên máy thật trước khi phát hành: Android 8 và Android 9+, ít nhất Pixel/Samsung, Wi-Fi và mạng di động, mạng có trang đăng nhập, đổi DNS thành công, khôi phục lựa chọn ban đầu.
- Chưa triển khai `VpnService`. Chỉ cân nhắc nếu có nhu cầu bộ lọc tùy chỉnh và kiểm thử thiết bị. Bản DNS-only cần sự đồng ý của người dùng, không ghi truy vấn, kiểm tra định tuyến IPv4/IPv6, DNS UDP/TCP, giới hạn gói/luồng và tài nguyên, chuyển mạng, xung đột VPN, thu hồi quyền, phục hồi kết nối khi lỗi và tắt dịch vụ.

Nguồn: [AdGuard Public DNS](https://adguard-dns.io/en/public-dns.html), [Android Settings intents](https://developer.android.com/reference/android/provider/Settings#ACTION_WIRELESS_SETTINGS), [Android VpnService](https://developer.android.com/reference/android/net/VpnService).
