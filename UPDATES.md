# Cập nhật Android qua GitHub Releases

- **Stable**: giữ cách kiểm tra cũ, đọc /releases/latest. Chỉ nhận bản thường, tag vX.Y.Z và APK NoAdsNoWorries-X.Y.Z.apk.
- **Preview**: chỉ bản có mã gói vn.noads.player.glass.preview tự động dùng kênh Preview. Đọc tối đa 100 mục phát hành mới nhất, chỉ xét GitHub *pre-release* đã công bố (không xét draft), tag dạng vX.Y.Z và APK NoAdsNoWorries-X.Y.Z-Preview.apk đã tải lên. App xét phiên bản số, không dựa vào thứ tự các mục GitHub trả về.
- Giữ mã gói và **cùng khóa ký Preview** với bản đang cài. Bản phát hành có versionName đúng X.Y.Z, versionCode tăng, APK có SHA-256 hợp lệ trong metadata GitHub. Không đổi khóa để sửa cập nhật. Không đưa khóa lên Git, tệp đính kèm hoặc log.
- v1.5.1 chưa hiểu kênh Preview: lần đầu nâng lên bản có tính năng này cần cài đè APK thủ công, bằng đúng mã gói và khóa ký. Từ đó mới kiểm thử bản Preview kế tiếp bằng nút Kiểm tra ngay. Các bản dùng mã gói hoặc chữ ký cũ không tự chuyển dữ liệu.
- Workflow chỉ kiểm thử và build bằng khóa thử nghiệm của runner; không giữ APK của CI, không dùng khóa ký đang phát hành, không tạo Release.
- Kiểm thử thiết bị: tạo playlist trên v1.5.1 Preview, cài đè bản hỗ trợ kênh khi đã ký đúng, rồi kiểm tra playlist. Khi một bản kế tiếp được phát hành thử có đủ metadata, thử Kiểm tra ngay → tải → cài → xác nhận phiên bản và playlist. Test một APK sai chữ ký hoặc sai mã gói chỉ với dữ liệu thử; app phải từ chối trước khi mở trình cài đặt.
