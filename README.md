# NoAdsNoWorries • Android 1.5.1 và iOS 1.5.0

**Bản thử hiện tại:** Android 1.5.2 Preview và iOS 1.5.0. Xem [lộ trình và phạm vi](ROADMAP.md), [hướng dẫn cập nhật](UPDATES.md), [sao lưu thư viện](LIBRARY_BACKUP.md) và [DNS Android](ANDROID-DNS.md).

**Bản thử nghiệm.** Xem [hướng dẫn dành cho iPhone và iPad](IOS.md) để chạy dự án SwiftUI. Phần dưới đây hướng dẫn dùng Android.

Trình xem video độc lập, giao diện tiếng Việt. Bản thử nghiệm dành cho Android 8.0 trở lên. Ứng dụng không cần đăng nhập, VPN, root, máy chủ riêng hay thay đổi modem. Không sửa ứng dụng YouTube chính thức và không lọc mạng cho ứng dụng khác.

## Cách dùng

1. Mở ứng dụng, nhập từ khóa hoặc dán liên kết video YouTube rồi nhấn nút mũi tên. Nút bảng nhớ tạm ở góc trên bên phải cho phép dán và mở ngay. Cũng có thể chọn **Chia sẻ → NoAdsNoWorries** từ YouTube.
2. Chạm vào kết quả. Nhấn **Toàn màn hình** để chuyển ngang, hoặc xoay điện thoại khi chế độ tự xoay của hệ thống đang bật. Nhấn Back để thoát toàn màn hình. Chọn độ phân giải nếu có nhiều lựa chọn. Nếu không phát được, chọn **Xem trong ứng dụng bằng web**, **Thử lại** hoặc **Mở ngoài**. Khi mở ngoài, ứng dụng đích quyết định việc hiển thị quảng cáo.
3. Chạm biểu tượng đánh dấu **Lưu video** để giữ liên kết và vị trí xem trên máy. Không tải tệp video. Chạm lại biểu tượng đánh dấu trong mục **Thư viện → Đã lưu** để xóa.
4. Bật **Cài đặt → SponsorBlock** nếu muốn tự tua qua phần tài trợ đã được cộng đồng đánh dấu. Tính năng này độc lập với quảng cáo được nền tảng phân phối.
5. Chọn **Cài đặt → Giảm độ trong suốt** để tăng độ tương phản. Ô tìm kiếm, nút dán và thanh điều hướng lấy mẫu hình nền, làm mờ và mô phỏng khúc xạ ở mép. Bảng trống Đã lưu và bảng Cài đặt khi vừa màn hình cũng dùng hiệu ứng này. Các thẻ còn lại dùng lớp sáng và viền. Không chụp nội dung video.
6. Trong **Cài đặt → Liquid Glass**, chạm vào một trong sáu hình xem trước để đổi giao diện. Ứng dụng tự lưu trên máy. Chọn **Cực quang** để trở về giao diện ban đầu.

## Chỉ xem · 1.5.0

Khi video đã mở trong trình phát gốc, đặt tay **ở giữa khung video** rồi kéo xuống, hoặc chọn **Chỉ xem** dưới video. Không bắt đầu từ mép trên điện thoại hoặc thanh tua. Trên Android, cũng có thể kéo xuống từ phần tiêu đề/thông tin khi phần này đã cuộn hết về đầu. Kéo nhẹ rồi thả để hủy. Video nằm giữa nền đen, giữ đúng tỷ lệ. Chạm để hiện điều khiển trong khoảng 3 giây. Vuốt lên từ giữa, chọn **Thoát Chỉ xem** hoặc nhấn Back để quay về. Nút **Thu nhỏ** ở màn hình xem bình thường vẫn mở mini player.

Không bật khi màn hình bị khóa cảm ứng, khi chỉ nghe, khi dùng PiP hay khi nguồn phát lỗi. Chế độ này không thay đổi trình phát web dự phòng Android.

## Điều khiển Android 1.5

- Chạm đúp vùng trống bên trái để lùi 10 giây hoặc bên phải để tiến 10 giây. Thanh tua và các nút trên video giữ chức năng riêng. Nhấn giữ để phát 2×, thả để trở về tốc độ cũ. Vuốt dọc bên trái chỉnh độ sáng cửa sổ, bên phải chỉnh âm lượng của ứng dụng. Nút khiên trên toàn màn hình khóa hoặc mở cảm ứng.
- Dưới video, chọn **＋ Danh sách** để tạo playlist và thêm hoặc bỏ video. Mở video từ kết quả hay playlist để tạo hàng đợi. Dùng nút bài trước/kế tiếp trên video, **Trước**, **Tiếp** ở bên dưới hoặc chọn bài từ **Hàng đợi**. Bật **Tự phát tiếp** trong Cài đặt nếu muốn tự chuyển bài. Thanh phát nhỏ hỗ trợ vuốt ngang, vuốt lên và kéo thanh tua.
- **Chỉ nghe** tắt track video khi có thể. Một số nguồn ghép sẵn vẫn truyền dữ liệu hình. **Hẹn giờ** có các mốc 5–90 phút, giảm âm lượng trong 30 giây cuối. Tốc độ tùy chỉnh từ 0,25× đến 3×.
- Chất lượng thủ công được ghi nhớ. Khi dùng chế độ tự động, ưu tiên HLS nếu có. Với nguồn cố định, ứng dụng chọn mức ban đầu theo mạng tính phí. Khi xem video có thể tua, hai mẫu băng thông liên tiếp có thể dẫn tới đổi mức sau 20 giây. Khi phải chờ tải lâu, ứng dụng có thể hạ mức sớm hơn. Chuyển nguồn có thể ngắt tiếng trong chốc lát. Khi liên tiếp gặp HTTP 403, ứng dụng thử một kiểu luồng khác nếu có, sau đó làm mới thông tin nguồn một lần. Nếu vẫn bị từ chối, ứng dụng dừng thử tự động.
- **Thư viện** gồm Đã lưu, Lịch sử và các playlist. Lịch sử giữ tối đa 60 video, mục Xem tiếp gợi ý video gần nhất và cho phép tìm thêm theo tên kênh. Chế độ riêng tư ngừng ghi lịch sử và vị trí mới, không xóa mục đã lưu. SponsorBlock có bộ đếm thời lượng đã tua.
- **Dynamic Glass** đổi tông nền và thẻ theo ảnh video. Tắt trong Cài đặt để giữ nền chủ đề. Khi dùng **Chỉ nghe**, chọn **Lặp bài** để phát lại một bài.
- **Dành cho bạn** ưu tiên video chưa xem từ các kênh hoặc tiêu đề quen thuộc. Máy lưu tối đa 120 kết quả tìm kiếm gần đây, dùng thêm video đã lưu và playlist. Xóa lịch sử để xóa bộ nhớ gợi ý. Bật riêng tư để ẩn gợi ý và dừng ghi kết quả.
- **Kiểm tra ngay** đọc bản phát hành ổn định mới nhất từ GitHub. Có thể bật tự kiểm tra khi mở Cài đặt. Chọn tải và giữ màn hình này mở. Sau khi xác minh, bấm cài đặt và xác nhận với Android. Nếu hệ thống yêu cầu cấp quyền cài từ nguồn này, quay lại và bấm cài lần nữa sau khi cấp quyền.

### Quy ước cập nhật Android

Với thẻ vX.Y.Z, đính kèm NoAdsNoWorries-X.Y.Z.apk có SHA-256 trong dữ liệu GitHub Releases. Giới hạn 100 MiB. Mã gói và bộ chứng thư ký phải trùng với bản đang cài, versionCode phải tăng và versionName phải khớp thẻ. Chỉ kiểm tra bản ổn định; nhánh và pre-release không phải bản cập nhật tự động. Bản 1.5.1 gửi thử dùng kênh **NoAdsNoWorries Preview** riêng (`.glass.preview`). Không thay thế 1.4.0/1.5.0 và không chuyển dữ liệu tự động. Dùng khóa phát hành ổn định do chủ dự án quản lý cho kênh chính thức.

## Phát dự phòng trên Android

Khi có lỗi, chạm **Xem trong ứng dụng bằng web** để mở trang YouTube trong Android WebView. Nhấn phát trên trang nếu cần. Ứng dụng gửi liên kết video và mốc thời gian nếu có, sử dụng trình phát của YouTube. Chạm nút quay lại để rời toàn màn hình hoặc trở về trình phát gốc. Nếu trang không tải được, dùng **Tải lại** hoặc **Mở ngoài**.

WebView cần JavaScript và có thể lưu cookie, dữ liệu trang trên máy. Chế độ riêng tư chỉ áp dụng cho lịch sử do ứng dụng quản lý. Chế độ web có thể hiển thị quảng cáo. Khi chuyển sang web, hẹn giờ của trình phát gốc bị tắt. Các chức năng SponsorBlock, hàng đợi, điều khiển nền và đồng bộ vị trí của Media3 không áp dụng cho trang web.

## Phát nền và cửa sổ nổi

- Khi **Phát nền** bật (mặc định), hãy đợi video bắt đầu phát rồi bấm Home hoặc khóa màn hình. Dùng điều khiển đa phương tiện để tạm dừng hoặc tiếp tục. Chạm thông báo để về ứng dụng.
- Tắt **Phát nền** dưới video nếu muốn tự tạm dừng khi chuyển ứng dụng hoặc khóa màn hình.
- Ở màn hình dọc, chọn **Cửa sổ nổi** để vào Picture-in-Picture nếu thiết bị hỗ trợ và đã cấp quyền này. Dùng điều khiển hệ thống để phóng to lại. Đóng cửa sổ nổi sẽ tạm dừng.
- Chạm mũi tên xuống **Thu nhỏ** hoặc nhấn Back ở màn hình xem dọc để vừa xem vừa tìm kiếm. Thanh phát có hình ở dưới cùng, phía trên bàn phím. Chạm hình hoặc tiêu đề để mở lại. Dùng nút phát/tạm dừng hoặc **×** để đóng và dừng. Vuốt bỏ ứng dụng khỏi danh sách gần đây cũng dừng phát. Không cần máy tính, modem tùy biến hay tài khoản Google.

## Quyền riêng tư và phạm vi

Ứng dụng dùng Internet, kiểm tra trạng thái mạng, quyền dịch vụ phát đa phương tiện và giữ CPU hoạt động khi phát. Tên video và kênh có thể hiện trên màn hình khóa. Tìm kiếm, hình thu nhỏ và video được tải trực tiếp từ nhà cung cấp. SponsorBlock mặc định tắt. Khi bật, ứng dụng gửi mã video đến sponsor.ajay.app. Không cần cung cấp mật khẩu, cookie hay chứng chỉ. Lịch sử, gợi ý và playlist được lưu trên máy. Quyền yêu cầu cài đặt gói chỉ dùng khi bạn chọn cài bản cập nhật. Dữ liệu lưu cục bộ không đồng bộ với tài khoản Google.

Nguồn phát phụ thuộc vào NewPipeExtractor và dịch vụ bên ngoài. Video yêu cầu đăng nhập, hạn chế khu vực, một số luồng trực tiếp hoặc định dạng đặc biệt có thể không mở được. Bản thử nghiệm chưa có tải ngoại tuyến, lọc DNS hệ thống hay đồng bộ kênh. Không cam kết loại bỏ toàn bộ quảng cáo.

## Biên dịch

Dùng JDK 17, Android SDK Platform 35, Build Tools 35.0.0 và kết nối tới Google Maven, Maven Central, JitPack. Đặt ANDROID_HOME trỏ tới SDK hoặc mở thư mục bằng Android Studio. Chạy ở thư mục chứa settings.gradle.

```sh
./gradlew testDebugUnitTest assembleDebug
```

Để tạo bản **NoAdsNoWorries Preview** cài riêng, dùng `./gradlew assembleDebug -PparallelInstall=true -PcontinuityPreview=true` (mã gói `vn.noads.player.glass.preview`). Giữ khóa debug riêng trong thư mục Android của người ký (ví dụ đặt `ANDROID_USER_HOME` trỏ đến thư mục riêng), ngoài Git và ngoài bất kỳ gói phát hành nào. Một bản tự build chỉ cài đè được nếu dùng đúng khóa đã ký bản đang cài.

Để tiếp tục kênh thử nghiệm cũ `vn.noads.player.glass.v150` khi có khóa ký gốc, dùng `./gradlew assembleDebug -PparallelInstall=true -PisolatedPreview=true`. Không gỡ bản cũ chỉ để khắc phục lỗi chữ ký.

Thêm riêng `-PparallelInstall=true` vào lệnh build để tạo bản cài song song có tên gói `vn.noads.player.glass.next`. Bản này có dữ liệu riêng, không cần gỡ bản 0.3.0 gốc hay bản 0.3.1 có đuôi .preview. Trên Windows dùng gradlew.bat. APK thử nghiệm ở app/build/outputs/apk/debug/app-debug.apk. Bản cài do bạn tự build có khóa ký khác bản thử nghiệm được gửi kèm. Nếu chữ ký khác, Android yêu cầu gỡ bản cũ trước và dữ liệu của ứng dụng sẽ mất. Không dùng khóa debug để phát hành sản phẩm.

## Thành phần

- Optics.kt tạo hình nền và mô phỏng thấu kính. Glass.kt định nghĩa màu sắc, hiệu ứng kính và biểu tượng. Artwork.kt vẽ hình minh họa. Browse.kt chứa ô tìm kiếm, thẻ chủ đề, danh sách và cài đặt.
- MainActivity.kt quản lý giao diện Compose, tìm kiếm, chia sẻ, lưu liên kết trên máy.
- Rules.kt kiểm tra liên kết và xác định vị trí kết thúc đoạn tài trợ. Bộ kiểm thử ở RulesTest.kt.
- VideoSource.kt cô lập NewPipeExtractor, OkHttp và API SponsorBlock.
- PlaybackService.kt quản lý MediaSession, ExoPlayer, chuyển nguồn, lưu vị trí và SponsorBlock kể cả khi giao diện thu nhỏ.
- MiniPlayer.kt và VideoMode.kt quản lý thanh phát khi duyệt danh sách và cách chuyển màn hình.
- Watch.kt hiển thị điều khiển và gắn màn hình phát vào dịch vụ. PlaybackPolicy.kt chọn nguồn, giới hạn số lần thử và tính tỷ lệ cửa sổ nổi.
- Xem [kiểm thử trên điện thoại](TESTING.md) và [thay đổi](CHANGELOG.md).

## Giấy phép và mã nguồn

NoAdsNoWorries được cung cấp theo GNU GPL v3. Xem LICENSE. Bản thử nghiệm không liên kết với YouTube, Google hay TeamNewPipe.

- NewPipeExtractor v0.27.1, TeamNewPipe, GPL v3 trở lên. https://github.com/TeamNewPipe/NewPipeExtractor/tree/v0.27.1
- AndroidX Compose và Media3, Apache 2.0. https://android.googlesource.com/platform/frameworks/support/ và https://github.com/androidx/media
- OkHttp 4.12.0, Apache 2.0. https://github.com/square/okhttp
- Coil 2.7.0, Apache 2.0. https://github.com/coil-kt/coil
- API SponsorBlock. https://sponsor.ajay.app/
