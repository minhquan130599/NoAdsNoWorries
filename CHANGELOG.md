# NoAdsNoWorries

## Android 1.5.2 • Preview (build 153)

- Kênh Preview kiểm tra bản thử nghiệm tương thích trên GitHub Releases. Không đổi kênh ổn định hay bỏ qua kiểm tra SHA-256, mã gói, phiên bản và chữ ký.
- Thư viện có xuất/nhập bản sao JSON do người dùng chọn. Bản nhập gộp video đã lưu và playlist sau khi xác nhận. Không xuất lịch sử, vị trí phát hay cài đặt.
- Thêm hướng dẫn bật DNS riêng tư của hệ thống. Không tạo VPN, không tự đổi cấu hình mạng; không chặn quảng cáo nằm trong video YouTube.
- Giữ nguyên mã gói và khóa ký của 1.5.1 Preview; các bản cũ khác mã gói không tự chuyển dữ liệu. Không thay đổi iOS hay lõi phát Android.

## Android 1.5.1 • Bản sửa lỗi (build 152)

- Khi phần tiêu đề/thông tin bên dưới video đã cuộn hết về đầu, kéo xuống thêm để bật Chỉ xem. Cuộn bình thường, kéo ngắn hoặc bắt đầu từ mép hệ thống không bật chế độ.
- Nút bài trước và bài tiếp theo trên video dùng cùng hàng đợi với các nút bên dưới. Không có bài kế cận thì nút tương ứng bị tắt.
- Chạm đúp vùng trống bên trái/phải tua lùi/tiến 10 giây. Nút phát ở giữa và thanh tua vẫn hoạt động bình thường.
- Kiểm tra cập nhật phân biệt GitHub chưa có bản ổn định, giới hạn lượt kiểm tra, lỗi kết nối và APK không hợp lệ. Tiếp tục xác minh SHA-256, phiên bản, mã gói và chữ ký.
- APK **NoAdsNoWorries Preview** dùng mã gói riêng `.glass.preview` và khóa debug dành riêng cho kênh này. Cài song song với 1.4.0/1.5.0, không cần gỡ và không chuyển dữ liệu tự động. Không đổi iOS hay trình phát web.

## 1.5.0 • Chỉ xem (thử nghiệm)

- Vuốt xuống từ giữa khung hình để xem video trên nền đen, không đổi trình phát. Vuốt lên để trở về. Android hỗ trợ thêm nút Back.
- Chạm một lần để hiện tạm điều khiển. Nút Thu nhỏ vẫn mở thanh phát nhỏ. Các cử chỉ hai bên và thanh tua Android không dùng để mở Chỉ xem.
- Android build 151: giữ Chỉ xem khi xoay màn hình, không coi việc cập nhật biểu tượng toàn màn hình là thao tác bấm. Cài đè được bản thử nghiệm build 150 cùng gói và khóa ký.
- Sửa lỗi Android: vẽ biểu tượng Phát ở mini player không còn đóng video đang tạm dừng.
- iOS giữ nguyên WKWebView và thẻ video. Chế độ này phụ thuộc cấu trúc trang, không áp dụng cho toàn màn hình do hệ điều hành quản lý.
- APK thử nghiệm độc lập dùng đuôi `.glass.v150`. Không thay thế bản 1.4.0 hay chuyển dữ liệu tự động.

## 1.4.0 • Bản thử nghiệm gộp các mốc 1.1–1.4

- Android điều chỉnh độ phân giải trong khi phát, bỏ qua nguồn lỗi và giữ trạng thái riêng tư khi làm mới sau HTTP 403.
- Dynamic Glass và gợi ý cục bộ cho Android và iOS. Android có lặp bài trong chế độ chỉ nghe. iOS thêm đĩa quay và thử tải lại.
- Android tải APK theo yêu cầu, kiểm tra SHA-256, phiên bản, gói và chữ ký trước khi mở trình cài đặt.
- Bản Android cài song song dùng đuôi .glass.next. Dữ liệu của các bản trước vẫn ở ứng dụng cũ.

## Android 1.0.1 • Bản thử nghiệm

- Đưa các lựa chọn xử lý lỗi lên trước danh sách điều khiển và thêm trình phát web do người dùng chủ động mở.
- Giới hạn việc thử lại khi các nguồn trả về HTTP 403 liên tiếp, giữ mốc phát để chuyển sang web nếu có.
- Bản iOS vẫn là 1.0.0.

## 1.0.0 • Bản thử nghiệm

- Thêm dự án iOS 16+ bằng SwiftUI và WebKit, thư viện riêng, nhạc theo danh sách, hẹn giờ khi app hoạt động và SponsorBlock tùy chọn.
- Android có cử chỉ phát video, tốc độ, chọn chất lượng theo mạng, âm thanh với đĩa xoay, hàng đợi, hẹn giờ giảm âm, lịch sử và chế độ riêng tư.
- Thêm màu theo ảnh bìa ở thanh phát nhỏ, tổng thời gian tua phần tài trợ và kiểm tra bản mới từ GitHub.
- Thêm kiểm thử Android, kiểm tra liên kết và thư viện Swift, build thiết bị và Simulator trên nhánh thử nghiệm.

## 0.3.5

- Chỉ hiển thị tên ứng dụng và phiên bản ở cuối màn hình Cài đặt. Thông tin giấy phép và thư viện vẫn có trong mã nguồn.

## 0.3.4

- Thêm bộ chọn Liquid Glass với hình xem trước cho Cực quang, Đại dương, Anh đào, Hoàng hôn, Ngọc bích và Than chì.
- Lưu lựa chọn trên thiết bị và giữ chế độ Giảm độ trong suốt độc lập.
- Đồng bộ màu nền, nút, thanh điều hướng, trình phát thu nhỏ và bìa đĩa nhạc.

## 0.3.3

- Mô phỏng khúc xạ và làm mờ hình nền ở ô tìm kiếm, nút dán và thanh điều hướng.
- Thêm hiệu ứng kéo giãn khi chuyển tab và viền phản chiếu theo hướng sáng.
- Giữ mã gói cài song song của 0.3.2.

## 0.3.2

- Thiết kế Liquid Glass với nền chuyển màu, thanh điều hướng nổi và các nút điều khiển đồng bộ trên trình phát và thanh thu nhỏ.
- Thêm thẻ chủ đề, hình minh họa vẽ trên máy và nút dán từ bảng nhớ tạm.
- Thêm tùy chọn Giảm độ trong suốt trong Cài đặt.
- Bản cài song song dùng mã gói vn.noads.player.glass và lưu dữ liệu riêng.

## 0.3.1

- Nút Toàn màn hình trên thanh phía trên và biểu tượng trên video chuyển sang chế độ ngang, ẩn thanh hệ thống. Back thoát toàn màn hình trước khi thu nhỏ.
- Khi tìm kiếm, giữ cùng phiên phát Media3 và hiển thị video ở đáy màn hình. Chạm để mở lại, phát, tạm dừng hoặc bấm × để đóng.
- Giữ vị trí cuộn khi quay lại kết quả. Thêm tùy chọn build cài song song và 6 kiểm thử trạng thái hiển thị.

## 0.3.0

- Đưa ExoPlayer và SponsorBlock vào MediaSessionService. Hỗ trợ nghe nền, khóa màn hình và điều khiển đa phương tiện.
- Thêm công tắc phát nền, lưu tùy chọn và nút cửa sổ nổi trên thiết bị hỗ trợ.
- Thêm mã lỗi HTTP hoặc mã lỗi phát sau khi đã thử các nguồn thay thế.
- Thêm kiểm thử tỷ lệ khung hình PiP cho video dọc, ngang và chưa có kích thước.

## 0.2.0

- Ưu tiên HLS khi có và cân bằng chất lượng ở 720p cho video thông thường.
- Giữ nguồn có sẵn tiếng và nguồn ghép hình với tiếng cùng độ phân giải. Nếu phát lỗi, thử các nguồn khác một lượt, kể cả những nguồn xếp trước nguồn đã chọn.
- Ưu tiên MP4 và âm thanh M4A cho luồng tách. Đặt lại mốc xem khi video gần kết thúc.
- Thêm 8 kiểm thử về lựa chọn nguồn, thử lại và lưu vị trí.

## 0.1.0

- Tìm kiếm, mở liên kết chia sẻ, lưu video, xem bằng Media3 và tùy chọn SponsorBlock.
