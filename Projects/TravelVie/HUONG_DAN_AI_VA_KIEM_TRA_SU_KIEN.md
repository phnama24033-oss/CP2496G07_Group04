# Quản lý sự kiện: kết quả kiểm tra và tích hợp AI (16/12/2026)

## 1. Cách cài
Chép đè các file trong gói này vào dự án TravelVie (giữ nguyên đường dẫn), rồi Clean and Build.
Không đổi cơ sở dữ liệu (dùng bảng AiSuggestion có sẵn).

Cấu hình khóa Gemini (không ghi vào code):
- Cách 1: biến môi trường `GEMINI_API_KEY`
- Cách 2: `asadmin create-jvm-options "-Dantravel.gemini.apiKey=KHOA_CUA_BAN"`
Khởi động lại GlassFish. Chưa có khóa thì tab AI hiện cảnh báo, phần còn lại vẫn chạy.

Đổi model sau kiểm thử, không cần sửa code, ví dụ:
`-Dantravel.gemini.models.BUDGET=gemini-3.6-flash,gemini-3.8-flash`
(tên tác vụ: BUDGET, TIMELINE, QUOTE, CHECKLIST, CLASSIFY, NOTICE, RISK, OPTIONS, SUMMARY)

## 2. Phân vai model (mỗi tác vụ tự chuyển sang model kế khi lỗi/hết quota)
| Tác vụ | Model chính | Dự phòng |
|---|---|---|
| Lập dự toán, Timeline, Phân tích báo giá | gemini-3.8-flash | gemini-3.6-flash |
| Checklist, Phân loại việc, Nội dung thông báo | gemini-3.5-flash-lite | gemini-3.1-flash-lite |
| Phân tích rủi ro, Phương án tổ chức (thử nghiệm) | gemini-4-hydrogen | 3.8-flash, 3.6-flash |
| Soạn tổng kết (đơn giản, tiết kiệm quota) | gemini-3.1-flash-lite | gemini-3.5-flash-lite |

## 3. AI làm gì với dữ liệu
Mọi kết quả AI là bản nháp (AiSuggestion = DRAFT). Chỉ điều hành phụ trách được Chấp nhận:
- Timeline, Checklist: tạo công việc trong timeline (sau khi kế hoạch được duyệt; bỏ qua việc trùng tên).
- Phân loại: thêm tiền tố nhóm vào tên việc, ví dụ "[Kỹ thuật] Setup sân khấu".
- Dự toán, báo giá, thông báo, rủi ro, phương án: lưu làm tham khảo (dự toán AI được so với dự toán hiện tại).
- Tổng kết: nút "Dùng làm bản tổng kết" chép vào ô tổng kết để chỉnh sửa.
Quản trị viên xem/nhờ AI được nhưng không chấp nhận. Giới hạn 6 lần gọi/phút/người.

## 4. Kết quả kiểm tra luồng chức năng (đọc code đối chiếu mô tả)
Đã có đủ: tạo sự kiện, chọn địa điểm và kiểm tra lịch trống, nhập/so sánh báo giá (đánh dấu thấp nhất),
lập dự toán, gửi duyệt, duyệt/từ chối, xác nhận với đối tác, timeline và phân công, cập nhật tiến độ và
trạng thái, ghi sự cố, hoàn thành kèm báo cáo (chi phí thực tế, sự cố, đánh giá). Ba luồng thay thế
(địa điểm hết chỗ, bị từ chối, đối tác từ chối) đều có.
Còn thiếu / lưu ý (chưa sửa, cần nhóm quyết định):
1. AI trước đây chỉ là khung: AiServiceImpl ném lỗi "chưa cài đặt", AiController rỗng. Đã làm đầy đủ trong gói này.
2. Nhân viên được phân công (hướng dẫn viên, kế toán) chưa có màn hình xem/cập nhật việc của mình;
   hiện chỉ điều hành phụ trách cập nhật tiến độ.
3. "Đánh giá" chỉ là văn bản tự do trong ô tổng kết, chưa có điểm sao (cần thêm cột nếu muốn).
4. Báo giá do điều hành nhập tay thay đối tác (chưa có cổng cho đối tác tự gửi báo giá).

## 5. Giao diện mới
Thanh tiến trình 10 bước theo đúng quy trình, câu gợi ý bước kế tiếp, thẻ thống kê đếm số chạy,
bộ lọc dạng nút, tab bo tròn, hiệu ứng xuất hiện, lớp phủ khi AI đang soạn, tôn trọng
chế độ giảm chuyển động của hệ điều hành. Nút "AI: ..." nhanh có ngay ở các tab Báo giá, Timeline, Sự cố, Tổng kết.

## 6. Đã kiểm thử gì
- Biên dịch sạch toàn bộ code EJB và controller mới (JDK 21, annotation Jakarta dùng bản giả).
- 49 ca kiểm thử với máy chủ Gemini giả: đổi model khi 503/429, thử lại khi model từ chối cấu hình thinking,
  dừng khi khóa sai (403), không rò khóa, chuẩn hóa/kẹp giá trị AI, phân quyền, giới hạn tốc độ,
  luồng tạo → chấp nhận → ra công việc, chặn chấp nhận trước khi duyệt.
- Giao diện: kiểm tra XML các trang xhtml, đối chiếu mọi biểu thức EL với controller, xem trước CSS/JS
  bằng trình duyệt (desktop và mobile).
Chưa làm được: chạy cả ứng dụng trên GlassFish + SQL Server và gọi Gemini thật (môi trường này không có).
Hãy thử một vòng đầy đủ trên máy bạn: tạo sự kiện, duyệt, bấm "Lập timeline", chấp nhận.
