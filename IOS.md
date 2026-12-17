# NoAdsNoWorries cho iPhone và iPad

Bản thử nghiệm 1.5.0 nhắm iOS và iPadOS 16 trở lên. Mã SwiftUI nằm trong thư mục `ios`. Phần tìm kiếm và phát nhúng trang di động YouTube bằng WebKit. Bộ lọc WebKit áp dụng cho yêu cầu bên thứ ba tới doubleclick.net, googlesyndication.com và googleadservices.com. Trình phát web có thể hiển thị quảng cáo và yêu cầu tương tác để phát. Không có máy chủ trung gian hoặc khóa API riêng.

## Chỉ xem

Khi video đang phát trong trang, vuốt xuống từ giữa hình hoặc chạm **Chỉ xem** ở thanh công cụ. Chạm một lần để hiện nút phát, tua và thoát. Vuốt lên từ giữa màn hình để quay về. Menu thu nhỏ vẫn nằm ở mũi tên xuống trên màn hình xem thường.

Ứng dụng chỉ đổi bố cục và áp dụng kiểu hiển thị tạm thời cho thẻ video đang mở trong WKWebView. Nếu trang không có video nội tuyến phù hợp, hãy phát video trong trang trước rồi thử lại. Trình phát toàn màn hình hệ thống, PiP và giao diện của trang ngoài tầm kiểm soát của ứng dụng có thể hoạt động khác.

## Chạy trên Simulator

Tải gói Simulator, giải nén trên máy Mac có Xcode và kéo thư mục NoAdsNoWorries.app vào iPhone Simulator đã khởi động. Có thể dùng Terminal trong thư mục vừa giải nén.

```sh
xcrun simctl install booted NoAdsNoWorries.app
xcrun simctl launch booted vn.noads.player.glass
```

## Chạy trên iPhone thật

Tệp `NoAdsNoWorries-iPhone-unsigned.ipa` nếu xuất từ quy trình CI là gói **chưa ký** cho thiết bị, không cài trực tiếp như bản đã ký. Không gửi thông tin đăng nhập Apple hoặc khóa ký lên kho mã nguồn.

1. Mở `ios/NoAdsNoWorries.xcodeproj` trong Xcode. Chọn target NoAdsNoWorries và phần Signing & Capabilities.
2. Chọn Team của bạn và đặt Bundle Identifier riêng nếu mã mặc định không khả dụng với Team đó.
3. Kết nối thiết bị, chọn thiết bị làm đích chạy, bấm Run. Chỉ ký trong môi trường Apple của bạn. Gói Simulator không cài được lên iPhone.
4. Để phân phối TestFlight cần cấu hình tài khoản nhà phát triển Apple, biểu tượng ứng dụng, thông tin quyền riêng tư và quy trình Archive riêng. Kho này không chứa chứng chỉ hoặc hồ sơ ký.

## Dùng thử

Bản 1.4.0 thêm Dynamic Glass, đĩa nhạc quay khi phát, thử tải lại và gợi ý cục bộ từ tiêu đề đã xem đối chiếu với video đã lưu hoặc playlist. Đĩa nhạc đi kèm trình phát web. Việc chọn chất lượng do trang YouTube quản lý.

- Trong Khám phá, nhập từ khóa hoặc dán URL YouTube. Khi nội dung web hiện ra, chạm phát nếu cần. Dùng nút mũi tên xuống để thu gọn và tiếp tục tìm kiếm. Khi chạm một kết quả khác, video đó thay thế video hiện tại.
- Dùng dấu trang để lưu hoặc bỏ lưu. Menu Danh sách dùng để tạo, thêm hoặc bỏ video. Trong Thư viện, chạm tên mục hiện tại để đổi giữa Đã lưu, Lịch sử và playlist.
- Có thể cuộn thanh công cụ ngang để tua, chỉnh tốc độ, hẹn giờ và mở ngoài. Các lệnh này, tự phát tiếp và SponsorBlock phụ thuộc thẻ video của trang. Hẹn giờ chỉ được kiểm tra khi ứng dụng thực thi. Không đảm bảo phát liên tục khi khóa màn hình. Nếu YouTube tự chuyển video thì hàng đợi web có thể khác danh sách đã chọn.
- Cài đặt có sáu bảng màu, giảm độ trong suốt, riêng tư, tự phát tiếp và SponsorBlock. Các lớp kính dùng Material của SwiftUI. Hiệu ứng khúc xạ tùy chỉnh và chế độ chỉ nghe hiện có trên Android.

## Dữ liệu và kiểm thử

Thư viện, lịch sử tối đa 60 mục, vị trí xem và tùy chọn lưu trong UserDefaults. Tắt ghi lịch sử chỉ ảnh hưởng dữ liệu xem mới trong ứng dụng. YouTube vẫn nhận truy vấn và lượt phát. WebKit dùng kho dữ liệu không lưu qua phiên. Khi bật SponsorBlock, ứng dụng gửi mã video đến sponsor.ajay.app. Nút kiểm tra bản mới mở GitHub Releases.

Trên macOS, chạy `swiftc ios/Library.swift ios/Tests/main.swift -o /tmp/check-noads && /tmp/check-noads`. Quy trình trong `.github/workflows/ios.yml` kiểm tra Swift, biên dịch hai đích, đóng gói Simulator và thử khởi động. Kiểm tra thêm trên thiết bị thật bằng danh sách trong TESTING.md.
