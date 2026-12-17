# Sao lưu thư viện Android

Trong **Thư viện**, chọn **Xuất bản sao** để lưu tệp JSON vào vị trí bạn chọn. Tên danh sách,
ID, tiêu đề và tên kênh của video được lưu; ảnh thumbnail, lịch sử xem, mốc đang xem,
gợi ý tìm kiếm, cài đặt và thông tin tài khoản không có trong tệp. Tệp không mã hóa;
hãy giữ riêng vì chứa danh sách video. Dữ liệu chỉ đi đến nơi bạn chọn trong hộp lưu của Android.

Để khôi phục, chọn **Nhập bản sao**, chọn tệp và xác nhận **Gộp thư viện**. Video cùng ID không
bị nhân đôi; trùng tên danh sách thì video mới được thêm sau các mục hiện có. Dữ liệu hiện tại
được ưu tiên và tệp lỗi hoặc không hỗ trợ không thay đổi thư viện.

Chỉ bản có nút **Xuất bản sao** mới tạo được tệp này. Không thể đọc trực tiếp dữ liệu của các
bản APK dùng mã gói khác; đừng gỡ bản cũ nếu danh sách chỉ còn ở bản đó. Cấu trúc SharedPreferences
hiện có giữ nguyên. Room/DataStore chưa được chuyển sang trong thay đổi này.

Kiểm thử: cài bản mới vào Android, tạo video đã lưu và playlist, xuất tệp; mở bản khác có
cùng tính năng hoặc làm thử trên hồ sơ sạch, nhập và kiểm tra tên và thứ tự. Nhập hai lần phải
không nhân bản video. Thử hủy xác nhận và chọn tệp lỗi; dữ liệu phải giữ nguyên.
