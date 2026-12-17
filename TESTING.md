# Kiểm thử NoAdsNoWorries • Android 1.5.1 và iOS 1.5.0

## Tự động

Chạy `./gradlew testDebugUnitTest assembleDebug` với JDK 17 và Android SDK 35. Báo cáo HTML nằm tại `app/build/reports/tests/testDebugUnitTest/index.html`. Các kiểm thử JVM bao phủ việc nhận liên kết, mốc SponsorBlock, chọn nguồn dự phòng, lưu vị trí và giới hạn tỷ lệ PiP. Chúng không xác nhận được phát âm thanh, giao diện hay hành vi hệ điều hành.

## Kiểm tra thực tế trên thiết bị

Dùng một video công khai không yêu cầu đăng nhập. Lặp lại với WiFi và dữ liệu di động nếu một mạng bị lỗi. Khi báo lỗi, ghi phiên bản Android, model điện thoại, thao tác và mã lỗi. Không gửi cookie hoặc URL nguồn phát tạm thời.

| Thao tác | Kết quả mong đợi |
| --- | --- |
| Chuyển tab, xoay máy và mở bàn phím | Vân nền uốn cong trong mép kính, chữ và biểu tượng vẫn sắc nét, thanh điều hướng không bị lệch |
| Chọn lần lượt sáu giao diện Liquid Glass | Đánh dấu đúng một lựa chọn. Nền, nút, đĩa nhạc và thanh điều hướng đổi màu ngay |
| Đổi giao diện rồi bật Giảm độ trong suốt và mở lại ứng dụng | Giữ cả hai lựa chọn |
| Chạm thẻ chủ đề | Hiện kết quả tìm kiếm liên quan |
| Bật Giảm độ trong suốt, đóng và mở lại | Nền các bảng đậm hơn và công tắc vẫn bật |
| Chạm nút bảng nhớ tạm với liên kết đã sao chép | Mở video từ liên kết đã sao chép |
| Tìm theo từ khóa rồi mở video | Có hình và âm thanh đồng bộ, tua được |
| Chọn video từ menu Chia sẻ của YouTube | Mở đúng video và dừng video cũ |
| Chuyển độ phân giải khi đang tạm dừng | Giữ vị trí và trạng thái tạm dừng |
| Bật phát nền, đợi video chạy rồi bấm Home, khóa màn hình 60 giây | Âm thanh tiếp tục. Điều khiển hệ thống hoạt động |
| Chạm thông báo phát | Trở lại đúng video, không phát hai luồng |
| Tắt phát nền và bấm Home | Tạm dừng, mở lại và bấm phát để tiếp tục |
| Mở cửa sổ nổi ở chế độ dọc, đổi ứng dụng, phóng to lại | Video vẫn phát, vị trí liên tục, tỷ lệ hợp lý |
| Đóng PiP | Âm thanh tạm dừng |
| Chạm Toàn màn hình khi đang xem dọc | Xoay ngang, ẩn thanh trạng thái và điều hướng, giữ nguyên thời gian |
| Back liên tiếp từ toàn màn hình | Lần đầu trở về dọc, lần sau thu nhỏ xuống cuối danh sách |
| Tìm kiếm mới khi video đang phát | Thanh video vẫn hiện phía trên bàn phím, âm thanh liên tục |
| Tạm dừng ở thanh nhỏ rồi chạm tiêu đề | Trở về video cũ, vẫn tạm dừng ở vị trí trước đó |
| Chọn kết quả khác hoặc đóng bằng × | Video mới thay thế video cũ hoặc dừng hoàn toàn khi đóng |
| Lưu video, xem một đoạn rồi quay lại và mở lại | Tiếp tục từ vị trí đã lưu nếu chưa gần cuối |
| Bật SponsorBlock với video đã đánh dấu | Tự tua qua đoạn tài trợ. Nếu API lỗi, phát vẫn tiếp tục |
| Tắt mạng, mở video, bật lại mạng rồi thử lại | Hiện lỗi, có thể thử lại hoặc mở bên ngoài |

## Kiểm tra bổ sung cho 1.0.0

- Trên Android và iOS, mở video công khai bằng từ khóa và URL, thu gọn, chọn video khác, lưu, thêm hai video vào playlist, thử bài kế, khởi động lại rồi kiểm tra dữ liệu.
- Thử bật riêng tư và mở video mới. Xác nhận video không có trong lịch sử. Xóa lịch sử và kiểm tra mục đã lưu cùng playlist vẫn còn.
- Trên Android, kiểm tra tua khi đang dừng, cử chỉ ở mỗi bên, giữ để phát 2× rồi thả, khóa toàn màn hình, hẹn giờ khi đang nghe và vuốt trên thanh phát nhỏ. Thử mất mạng khi tự chuyển bài.
- Trên iOS, xác minh hình và tiếng trong WebKit, thử đổi chiều, kiểm tra quay lại tìm kiếm, điều khiển web, chuyển bài và hẹn giờ khi đang mở ứng dụng. Thử cả iPad lẫn iPhone. Xác minh trình phát web không yêu cầu đăng nhập với video thử đã chọn.
- Không coi việc build, khởi động mô phỏng hoặc chạy kiểm thử đơn vị là xác nhận phát trực tuyến hoặc chặn quảng cáo thực tế.

## Android 1.0.1

- Với nguồn liên tục trả HTTP 403, kiểm tra ứng dụng dừng sau tối đa hai lần thử mỗi lượt và một lần làm mới nguồn. WebView chỉ mở khi được chọn.
- Khi đang xem dở, kiểm tra địa chỉ YouTube nhận đúng mã video và số giây, không đưa URL luồng tạm thời sang web.
- Trên thiết bị có WebView, kiểm tra phát thủ công, toàn màn hình, xoay, Back hai lần, tắt mạng, tải lại và mở ngoài. Kiểm tra không phát đồng thời hai nguồn.
- Với WebView không khả dụng, kiểm tra có thông báo và vẫn dùng được nút mở ngoài.

## Kiểm tra 1.4.0 trên máy thật

- Android, chọn tự động với video dài có nhiều nguồn cố định. Giảm băng thông, sau đó khôi phục. Kiểm tra mốc phát, việc bỏ qua nguồn lỗi và xác nhận chọn thủ công giữ nguyên độ phân giải.
- Đổi video có màu ảnh khác nhau, tắt Dynamic Glass, bật giảm trong suốt và thử lặp một bài. Trên iOS kiểm tra đĩa dừng khi tạm dừng.
- Xem video, quay lại khám phá và kiểm tra gợi ý. Bật riêng tư giữa lượt tìm kiếm và xóa lịch sử. Mở lại để kiểm tra.
- Dùng bản cũ hơn được ký bằng cùng khóa để kiểm tra tải từ GitHub. Thử từ chối quyền cài đặt, hủy cài đặt và thử lại. Xác nhận APK đã sửa, khác khóa hoặc khác gói bị từ chối.


## Chỉ xem 1.5.0

- Chạy `./gradlew testDebugUnitTest -PfocusUiTest=true` để thêm kiểm thử Robolectric với MainActivity, Compose và Media3. Video giả lập chỉ được đưa vào hàng đợi ở mốc 23,456 giây, không tải hay giải mã. Bài kiểm thử này không xác nhận chất lượng phát hoặc tiếng trên thiết bị thật.
- Với video ngang và dọc đang phát, kéo xuống từ vùng giữa. Xác nhận nền đen, tâm video trùng tâm màn hình và không cắt hình. Chạm để hiện tạm điều khiển. Vuốt lên, lặp lại với Back trên Android. Kiểm tra không mất tiếng, không phát từ đầu, không nhảy mốc và vẫn giữ tốc độ.
- Thử kéo ngắn, hủy cảm ứng, kéo chéo, kéo thanh tua, vuốt từ mép trên và chỉnh sáng/âm lượng hai bên. Không thao tác nào được tự bật Chỉ xem. Kiểm tra thêm chế độ khóa cảm ứng, quay ngang, PiP, chế độ Chỉ nghe, trường hợp mất nguồn phát và chuyển bài.
- Bấm Thu nhỏ ở màn hình xem thường rồi tiếp tục tìm kiếm. Trên iOS, cuộn trang ngoài vùng video, bật Chỉ xem khi đang có đĩa nhạc, thử thoát và kiểm tra trang video vẫn tương tác được.


## Android 1.5.1

- Từ khu vực tiêu đề/thông tin, thử cuộn bình thường và kéo xuống tiếp khi về đầu trong cùng một cử chỉ. Xác nhận chỉ bật Chỉ xem nếu phần kéo dư đủ dài. Thử kéo từ mép, kéo ngắn và hủy giữa cử chỉ.
- Bắt đầu phát từ danh sách có ít nhất ba video. Thử nút trước/sau trên video, rồi so với các nút tương ứng bên dưới. Video đầu không có bài trước, video cuối không có bài kế. Link mở riêng không tự tạo hàng đợi.
- Với video có thể tua, chạm đúp vùng trống bên trái/phải, cả khi hiện hay ẩn điều khiển. Tua đúng 10 giây hoặc tới đầu/cuối nếu còn ít hơn. Chạm nút giữa vẫn phát/tạm dừng và thao tác trên thanh tua không đổi.
- Kiểm tra cập nhật với GitHub chỉ có pre-release, tắt mạng và với bản ổn định mới hợp lệ. Phân biệt các thông báo; không cài APK sai mã gói hoặc sai chữ ký.
