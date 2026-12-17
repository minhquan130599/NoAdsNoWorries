# NoAdsNoWorries Preview 0.2.0 · Chrome / Edge

Bản thử nghiệm, mặc định tắt cả ba mô-đun. Bản này tập trung YouTube, đồng thời giữ bộ lọc DNR tổng quát ở một công tắc riêng. Không thể bảo đảm mọi quảng cáo biến mất vì YouTube có thể thay đổi giao diện hoặc cách phát.

| Mục | Hoạt động |
|---|---|
| **Lọc YouTube** | Xin quyền riêng cho `https://www.youtube.com/*`, đăng ký script chạy đầu tài liệu trong đúng trang và frame chính. Chỉ bỏ các khóa quảng cáo ở gốc dữ liệu player đã nhận dạng. CSS ẩn các thành phần quảng cáo có tên xác định; bộ quan sát chạy gộp khi giao diện đổi và chỉ bấm nút bỏ qua nếu nút của trình phát thực sự hiển thị. |
| **Lọc tên miền bên thứ ba** | MV3 DNR chặn một số loại tài nguyên phụ từ 5 tên miền đóng gói sẵn. Không chặn điều hướng trang chính. Tên miền ngoại lệ áp dụng cho chính tên miền đó và các tên miền con; không ảnh hưởng công tắc YouTube hay SponsorBlock. |
| **SponsorBlock** | Tùy chọn riêng cho video YouTube dạng `/watch`. Khi bật và cấp quyền riêng, mã video được gửi tới SponsorBlock để tìm đoạn tài trợ; không gửi URL đầy đủ, cookie hay tài khoản. [Chi tiết mô-đun](SPONSORBLOCK.md). |
| **Số liệu** | Chỉ lưu tổng ô quảng cáo được script nhận thấy đã bị ẩn bằng CSS và số lần nó gọi nút bỏ qua. Không phải tổng quảng cáo đã chặn, không tính DNR. Không lưu URL, mã video, nội dung tài khoản hay gửi số liệu lên máy chủ. |

Sau khi bật hoặc tắt Lọc YouTube/SponsorBlock, **tải lại tab YouTube** để cập nhật script chạy đầu tài liệu. Các nút bật/tắt có thể dùng độc lập. Tab cũ đã chèn script YouTube phải tải lại để thật sự gỡ script và CSS. Nếu gặp lỗi phát, thử tắt lọc YouTube rồi tải lại; không cần tắt cả tiện ích hay đổi trình duyệt. Chưa hỗ trợ Safari/Firefox hoặc YouTube trong ứng dụng điện thoại.

## Thiết kế và đối chiếu bản cũ

Giữ TypeScript, WXT, MV3; dùng Preact/Tailwind cho popup, DNR cho bộ lọc mạng tổng quát, và script YouTube phạm vi hẹp cho dữ liệu player, CSS và điều hướng SPA. Không sao chép mã nguồn của tiện ích tham chiếu; không yêu cầu `<all_urls>`, `webRequest`, mọi khung hoặc tải quy tắc từ xa. Không né cảnh báo hay phát hiện của trang. Lọc JSON ngừng ở 3 khóa gốc đã liệt kê trong mã; không sửa luồng video, thông tin đăng nhập hay dữ liệu tài khoản. Kênh dữ liệu hỗ trợ là ytInitialPlayerResponse và Response.json() tại đúng endpoint player, không bao phủ mọi XHR, luồng phát hay schema mới.

## Build và kiểm thử

Cần Node.js 22.18+ và npm:

```sh
npm ci
npm test
npm run zip
```

Mở `chrome://extensions` hoặc `edge://extensions` trong **hồ sơ thử**, bật chế độ nhà phát triển, chọn **Load unpacked** từ thư mục đã giải nén hoặc `.output/chrome-mv3`.

1. Mở popup: cả ba công tắc phải tắt. Bật Lọc YouTube, từ chối quyền để xác nhận trạng thái không bị hiểu nhầm; sau đó bật và cấp quyền, tải lại YouTube.
2. Kiểm tra một video thường, nguồn cấp, Shorts và đổi video không tải cả trang. Xác nhận tìm kiếm/đăng nhập và điều khiển video bình thường. Tắt Lọc YouTube và tải lại: script không còn được đăng ký; bộ lọc DNR giữ nguyên lựa chọn riêng.
3. Với bộ lọc tên miền, kiểm tra một yêu cầu bên thứ ba khớp quy tắc và một yêu cầu không khớp. Thêm ngoại lệ cho tên miền trang gửi yêu cầu rồi tải lại trang; xóa ngoại lệ và thử lại.
4. Bật SponsorBlock và thử một video có đoạn tài trợ đã biết. Tắt và tải lại: không còn truy vấn SponsorBlock. Tab không phải YouTube, Shorts, video không rõ thời lượng và lỗi API không được làm gián đoạn phát video.

Các kiểm thử tự động xác nhận manifest, phạm vi DNR, dữ liệu player mô phỏng và lọc đoạn tài trợ. Cần xác nhận thực tế các bước trên bằng trình duyệt có thể chạy extension; kiểm thử mô phỏng không chứng minh hiệu quả trên YouTube hiện tại.

- [WXT: entrypoints](https://wxt.dev/guide/essentials/entrypoints.html)
- [Chrome: khai báo lọc mạng](https://developer.chrome.com/docs/extensions/reference/api/declarativeNetRequest)
- [Chrome: API scripting](https://developer.chrome.com/docs/extensions/reference/api/scripting)
