# Bỏ qua tài trợ qua SponsorBlock (Chrome/Edge)

Tính năng riêng cho trang `https://www.youtube.com/watch?v=…`, **mặc định tắt**.
Chỉ tua qua đoạn tài trợ do cộng đồng đánh dấu, không chặn quảng cáo video do YouTube chèn.
Không hỗ trợ livestream, Shorts, khung nhúng hoặc nội dung có thời lượng chưa xác định.
Mốc tài trợ có thể thiếu hoặc cũ; lỗi, ngoại tuyến và kết quả không hợp lệ không làm gián đoạn phát.

## Tích hợp WXT

- Popup lưu `sponsorBlockEnabled` và chỉ yêu cầu quyền tùy chọn
  `https://sponsor.ajay.app/*` khi người dùng chọn bật. Thông báo rằng SponsorBlock
  nhận ID video công khai và có thể thấy IP mạng như mọi yêu cầu HTTPS. Không gửi
  URL đầy đủ, tên tài khoản, cookie, lịch sử, sự kiện xem hay dữ liệu biểu quyết.
- Chỉ gọi `fetchSponsorSegments(videoId, signal)` trong background. Trước khi gọi,
  xác thực message, ID và sender là trang xem YouTube khớp ID yêu cầu, cài đặt đang bật,
  và quyền cho origin đã được cấp. Không mở endpoint tùy ý theo yêu cầu content script.
  Đọc lại trạng thái trước khi trả kết quả; hạn mạng được giới hạn 6 giây.
- Content riêng cho trang YouTube gắn `mountSponsorBlock({ requestSegments, initialEnabled })`;
  adapter gửi ID qua runtime message và loại kết quả nếu signal đã hủy. Không truyền
  AbortSignal qua message. Gọi `setEnabled(false)` khi tắt hoặc mất quyền; `dispose()`
  khi entrypoint dừng. Controller không dùng lưu trữ hay log và giữ mốc chỉ trong phiên video.
  Khi chuyển video trên cùng trang, controller hủy phiên cũ, bỏ phản hồi tới muộn và chờ nguồn video đổi.
- Test độc lập: `node --test scripts/sponsorblock.test.mjs` từ `extension/` với Node 22+ hỗ trợ
  strip kiểu TypeScript (Node khuyến nghị 24). Tất cả lookup trong test được mô phỏng.
  Thử lại trong Chrome/Edge với quyền từ chối, bật/tắt, video công khai, đổi video liên tiếp và video live.

Nguồn API: [SponsorBlock API Docs](https://github.com/ajayyy/SponsorBlock/wiki/API-Docs/).
