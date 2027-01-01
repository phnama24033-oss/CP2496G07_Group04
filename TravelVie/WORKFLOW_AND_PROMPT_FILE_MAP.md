# TravelVie — Quy trình nghiệp vụ và bản đồ file theo prompt

Tài liệu này gom các prompt P00, A1–A9, B1–B3, C1–C10, D1–D5, E1–E4 và F1–F2 thành quy trình nghiệp vụ xuyên suốt, đồng thời chỉ ra các file chính trong source liên quan tới từng prompt.

> Đây là bản đồ file chính để định hướng đọc và bảo trì, không phải danh sách mọi file trong repository. Các service dùng chung được nhắc lại ở phần tương ứng.

## 1. Vai trò và nguyên tắc xuyên suốt

Các vai trò nghiệp vụ: `CUSTOMER`, `OPERATOR`, `TOUR_CREATOR`, `GUIDE`, `ACCOUNTANT`, `ADMIN`.

- Controller nhận thao tác và gọi service; kiểm tra quyền, dữ liệu và chuyển trạng thái phải được thực hiện tại service.
- Tiền dùng `BigDecimal`; số liệu thanh toán phải được tính ở server.
- Cập nhật trạng thái cần điều kiện trạng thái cũ để tránh xử lý lặp hoặc đồng thời.
- Thao tác quan trọng cần ghi `AuditLog`; thông báo nghiệp vụ được ghi vào `Notification`.
- Dữ liệu cá nhân chỉ hiển thị cho vai trò/tài khoản có quyền; khách và hướng dẫn viên chỉ truy cập dữ liệu thuộc mình.
- Dòng `CashEntry` đã `PAID` hoặc `FAILED` không được sửa như một dòng đang chờ; sai sót cần xử lý theo nghiệp vụ bù trừ.
- `PeriodGuard` ngăn ghi dữ liệu vào kỳ thuế đã chốt.

File nền:

- [AbstractService.java](TravelVie-ejb/src/java/com/antravel/common/AbstractService.java)
- [BusinessException.java](TravelVie-ejb/src/java/com/antravel/common/BusinessException.java)
- [BusinessRules.java](TravelVie-ejb/src/java/com/antravel/common/BusinessRules.java)
- [IConstants.java](TravelVie-ejb/src/java/com/antravel/common/IConstants.java)
- [PeriodGuard.java](TravelVie-ejb/src/java/com/antravel/common/PeriodGuard.java)
- [BaseController.java](TravelVie-war/src/java/com/antravel/common/BaseController.java)
- [RoleAccess.java](TravelVie-war/src/java/com/antravel/common/RoleAccess.java)
- [AuthFilter.java](TravelVie-war/src/java/com/antravel/account/servlet/AuthFilter.java)
- [AuditService.java](TravelVie-ejb/src/java/com/antravel/account/service/AuditService.java), [AuditServiceImpl.java](TravelVie-ejb/src/java/com/antravel/account/service/AuditServiceImpl.java)
- [layout.xhtml](TravelVie-war/web/WEB-INF/templates/layout.xhtml)

## 2. Quy trình nghiệp vụ end-to-end

### 2.1 Cấu hình trước khi vận hành

1. Admin quản lý danh mục bảo hiểm và nhà hàng; dữ liệu gói/giá được dùng cho đơn mới, còn đơn đã tạo giữ số tiền chụp tại thời điểm đặt.
2. Kế toán cấu hình thuế suất đang áp dụng; mỗi giao dịch mới chụp mức thuế tại thời điểm phát sinh.
3. Chính sách hủy được chọn theo tour hoặc chính sách mặc định.
4. Mẫu hợp đồng đang hoạt động được dùng để tạo bản chụp hợp đồng khi đơn được xác nhận.

Prompt: P00, F1, F2, D1, C8, B1.

### 2.2 Tạo đơn và giữ chỗ

1. Khách tự đặt tour theo A1; Điều hành có thể tạo đơn hộ theo A2.
2. Hệ thống kiểm tra chuyến còn nhận đặt, số chỗ, hành khách, độ tuổi và bảo hiểm; giá cuối cùng được tính tại server.
3. Đơn mới ở trạng thái `HOLDING` với thời hạn giữ chỗ. Chỗ được tính theo dữ liệu chuyến/đơn hiện hành.
4. Điều hành xem danh sách đặt chỗ theo chuyến ở A3 và xử lý hàng đợi đơn `PENDING` ở A4.

Prompt: A1, A2, A3, A4.

### 2.3 Thu tiền

**Thanh toán online (C1):**

1. Khách bắt đầu thanh toán cho đơn `HOLDING`; hệ thống tạo `CashEntry IN/BOOKING/PENDING`.
2. Callback được kiểm tra chữ ký, thời gian, mã tham chiếu và số tiền.
3. Callback hợp lệ thành công chuyển giao dịch sang `PAID`, đơn sang `PENDING`, lập hóa đơn và ghi audit/notification.
4. Callback thất bại chuyển giao dịch sang `FAILED`; giao dịch lệch tiền giữ ở `PENDING` để Kế toán xử lý.

**Thanh toán ngoại tuyến (C2):**

1. Điều hành ghi nhận tiền mặt/chuyển khoản đủ toàn bộ số tiền.
2. Tạo `CashEntry IN/BOOKING/PAID`, đơn chuyển `HOLDING` → `PENDING`.
3. Lập hóa đơn; khoản thu mới để chưa đối chiếu cho Kế toán hậu kiểm.

Prompt: C1, C2. Tác vụ hết hạn giữ chỗ A8 xử lý các đơn chưa thanh toán; tiền về sau khi đơn đã hết hạn được chuyển sang nhánh giao dịch ngoại lệ C6, không tự khôi phục đơn.

### 2.4 Điều hành xác nhận hoặc từ chối

- Đơn `PENDING` chỉ được xác nhận khi đã thu đủ và chuyến còn hợp lệ. Xác nhận chuyển đơn sang `CONFIRMED`, đồng thời tạo hợp đồng và thông báo.
- Từ chối yêu cầu lý do, chuyển đơn sang `REJECTED` và tạo yêu cầu hoàn tiền `OUT/REFUND/PENDING`.
- Khách xem lịch sử đơn ở A5 và có thể gửi lại yêu cầu xử lý sau thời gian chờ ở A6.

Prompt: A4, A5, A6, B1, B2.

### 2.5 Hủy đơn và hủy chuyến

- Khách xem tiền hoàn dự kiến, sau đó xác nhận hủy; hệ thống tính lại tiền hoàn tại thời điểm hủy.
- Đơn đã thu tiền có thể sinh yêu cầu hoàn `OUT/REFUND/PENDING`; hợp đồng/hóa đơn liên quan đổi trạng thái phù hợp.
- Hủy chuyến tạo nhánh hủy hàng loạt đơn còn hiệu lực và hoàn theo quy tắc dành cho chuyến bị hủy.
- Sau đó Kế toán xử lý yêu cầu hoàn tiền, ghi mã giao dịch hoàn và chuyển khoản hoàn sang `PAID`.

Prompt: A7, A9, B2, B3, C7, D2.

### 2.6 Đối chiếu và xử lý giao dịch ngoại lệ

1. Kế toán xem tổng quan thanh toán ở C3.
2. Kế toán đối chiếu sao kê/tiền mặt ở C4; khoản thu đủ điều kiện được đặt `reconciledAt`.
3. Kế toán hậu kiểm khoản thu chưa đối chiếu ở C5. Báo sai sót không sửa trực tiếp dòng `PAID`; nghiệp vụ dùng dòng bù trừ và cảnh báo phù hợp.
4. Giao dịch treo, thất bại, tiền về muộn hoặc lệch số tiền được phân luồng ở C6.
5. Yêu cầu hoàn được theo dõi và thanh toán ở C7.

Prompt: C3, C4, C5, C6, C7.

### 2.7 Sổ sách, công nợ, hóa đơn và thuế

- Sổ thu chi ghi nhận các loại khoản được phép nhập thủ công; khoản đã `PAID` không sửa trực tiếp (C9).
- Công nợ đối tác được gợi ý/lập sau chuyến, theo dõi phần còn lại và tạo khoản thanh toán gắn với công nợ (C10).
- Hóa đơn phát sinh từ luồng thu tiền; Kế toán tìm, in, hủy hoặc lập lại nếu kỳ chưa chốt (B1, D2).
- Kế toán tính kê khai theo tháng; khi chốt kỳ, `PeriodGuard` chặn các thao tác ghi liên quan tới kỳ đã khóa (D1, D3).

Prompt: B1, D1, D2, D3, C9, C10.

### 2.8 Hoa hồng, lịch sử hướng dẫn viên và báo cáo

- Kế toán tính hoa hồng cho hướng dẫn viên của chuyến đã hoàn thành, lưu đề xuất và tạo khoản chi; việc chi được xác nhận bằng chứng từ (D4).
- Hướng dẫn viên chỉ xem được hoa hồng và lịch sử chuyến của chính mình (D5).
- Báo cáo tài chính/doanh thu, dashboard, báo cáo tour/HDV/danh mục/độ trễ và doanh thu của người tạo tour dùng chung nguồn `ReportService` (E1–E4).

### 2.9 Nội dung Cẩm nang, Cộng đồng và đánh giá

- Cẩm nang (`Article.articleType=GUIDE`) là nội dung biên tập của OPERATOR/GUIDE/ADMIN: tác giả lưu nháp, gửi duyệt, Admin duyệt/từ chối; bài được duyệt mới xuất hiện công khai và có thể gắn tour/gói sự kiện đã công khai.
- Cộng đồng (`Article.articleType=COMMUNITY`) là nội dung chia sẻ của CUSTOMER/GUIDE/OPERATOR: bài được kiểm tra từ cấm rồi xuất bản trực tiếp; tác giả có thể sửa/ẩn bài, người đăng nhập tương tác và bình luận. Bài do OPERATOR tạo có thể gắn tour và sự kiện đã công bố cho khách bằng các bảng liên kết hiện có.
- Bình luận/FAQ/ảnh kiểm duyệt dùng chung một số service nhưng áp dụng quy tắc riêng theo loại bài. Đánh giá sau tour là luồng riêng gắn với booking/chuyến đã hoàn tất, không phải đánh giá bài viết.
- Công cụ quảng bá cẩm nang tạo bản nháp theo mẫu thuần Java từ dữ liệu tour/gói sự kiện đang gắn và thông tin Điều hành nhập; không gọi AI hay gửi dữ liệu ra dịch vụ ngoài. Slideshow WebM được tạo trên trình duyệt và lưu ngoài CSDL. Ảnh không được tự phân tích để tạo chú thích; tác giả cần bổ sung nội dung ảnh.
- Sơ đồ trạng thái, file map, quyền hiện có và các điểm còn thiếu theo yêu cầu được ghi trong [CONTENT_GUIDE_AND_COMMUNITY_FLOW.md](CONTENT_GUIDE_AND_COMMUNITY_FLOW.md).

## 3. Bản đồ prompt → file

### Tài khoản — Thông tin cá nhân

Trang hồ sơ cho phép sửa thông tin cá nhân và ảnh đại diện; đổi email/SĐT cần xác thực OTP tới thông tin mới.

| Chức năng | File chính |
|---|---|
| Xem/sửa hồ sơ và tải ảnh từ thiết bị | [ProfileController.java](TravelVie-war/src/java/com/antravel/account/controller/ProfileController.java); [AC_Profile.xhtml](TravelVie-war/web/AC_Profile.xhtml); [profile.css](TravelVie-war/web/resources/css/profile.css); [profile.js](TravelVie-war/web/resources/js/profile.js); [AvatarStorage.java](TravelVie-war/src/java/com/antravel/account/controller/AvatarStorage.java); [AvatarImageServlet.java](TravelVie-war/src/java/com/antravel/account/servlet/AvatarImageServlet.java) |
| Xác thực đổi email/SĐT | [ContactChangeBean.java](TravelVie-ejb/src/java/com/antravel/account/service/ContactChangeBean.java); [AuthCodeSender.java](TravelVie-ejb/src/java/com/antravel/account/service/AuthCodeSender.java); [AccountServiceImpl.java](TravelVie-ejb/src/java/com/antravel/account/service/AccountServiceImpl.java) |

### Nhóm A — Đặt tour

| Prompt | File chính |
|---|---|
| A1 — Khách đặt tour | [BookingController.java](TravelVie-war/src/java/com/antravel/booking/controller/BookingController.java); [BookingService.java](TravelVie-ejb/src/java/com/antravel/booking/service/BookingService.java); [BookingServiceImpl.java](TravelVie-ejb/src/java/com/antravel/booking/service/BookingServiceImpl.java); [BookingView.java](TravelVie-ejb/src/java/com/antravel/booking/service/BookingView.java); [BK_DatTour.xhtml](TravelVie-war/web/BK_DatTour.xhtml) |
| A2 — Điều hành đặt hộ | [OperatorBookingController.java](TravelVie-war/src/java/com/antravel/booking/controller/OperatorBookingController.java); [BookingSource.java](TravelVie-ejb/src/java/com/antravel/booking/service/BookingSource.java); [BK_DatHo.xhtml](TravelVie-war/web/BK_DatHo.xhtml); [BK_PhieuGiuCho.xhtml](TravelVie-war/web/BK_PhieuGiuCho.xhtml) |
| A3 — Đặt chỗ theo chuyến | [DepartureBookingsController.java](TravelVie-war/src/java/com/antravel/booking/controller/DepartureBookingsController.java); [DeparturePassengerExportWriter.java](TravelVie-war/src/java/com/antravel/booking/util/DeparturePassengerExportWriter.java); [BK_DSTheoChuyen.xhtml](TravelVie-war/web/BK_DSTheoChuyen.xhtml) |
| A4 — Xác nhận/từ chối/ưu tiên | [PendingBookingController.java](TravelVie-war/src/java/com/antravel/booking/controller/PendingBookingController.java); [BK_DonChoXuLy.xhtml](TravelVie-war/web/BK_DonChoXuLy.xhtml); [DocumentService.java](TravelVie-ejb/src/java/com/antravel/document/service/DocumentService.java); [DocumentServiceImpl.java](TravelVie-ejb/src/java/com/antravel/document/service/DocumentServiceImpl.java) |
| A5 — Lịch sử đặt tour | [BookingHistoryController.java](TravelVie-war/src/java/com/antravel/booking/controller/BookingHistoryController.java); [BK_LichSu.xhtml](TravelVie-war/web/BK_LichSu.xhtml); [BookingServiceImpl.java](TravelVie-ejb/src/java/com/antravel/booking/service/BookingServiceImpl.java) |
| A6 — Gửi lại yêu cầu xác nhận | [BookingHistoryController.java](TravelVie-war/src/java/com/antravel/booking/controller/BookingHistoryController.java); [BK_LichSu.xhtml](TravelVie-war/web/BK_LichSu.xhtml); [BookingService.java](TravelVie-ejb/src/java/com/antravel/booking/service/BookingService.java); [BookingServiceImpl.java](TravelVie-ejb/src/java/com/antravel/booking/service/BookingServiceImpl.java) |
| A7 — Hủy đơn/tiền hoàn dự kiến | [BookingHistoryController.java](TravelVie-war/src/java/com/antravel/booking/controller/BookingHistoryController.java); [BK_LichSu.xhtml](TravelVie-war/web/BK_LichSu.xhtml); [BookingServiceImpl.java](TravelVie-ejb/src/java/com/antravel/booking/service/BookingServiceImpl.java); [CancelPolicy.java](TravelVie-ejb/src/java/com/antravel/entity/CancelPolicy.java) |
| A8 — Tự hết hạn giữ chỗ | [BookingExpiryTimer.java](TravelVie-ejb/src/java/com/antravel/booking/service/BookingExpiryTimer.java); [BookingExpiryWorker.java](TravelVie-ejb/src/java/com/antravel/booking/service/BookingExpiryWorker.java); [BookingExpiryWorkerImpl.java](TravelVie-ejb/src/java/com/antravel/booking/service/BookingExpiryWorkerImpl.java); [BookingExpiryResult.java](TravelVie-ejb/src/java/com/antravel/booking/service/BookingExpiryResult.java) |
| A9 — Hủy đơn theo chuyến bị hủy | [DepartureCancellationWorker.java](TravelVie-ejb/src/java/com/antravel/booking/service/DepartureCancellationWorker.java); [DepartureCancellationWorkerImpl.java](TravelVie-ejb/src/java/com/antravel/booking/service/DepartureCancellationWorkerImpl.java); [DepartureCancellationResult.java](TravelVie-ejb/src/java/com/antravel/booking/service/DepartureCancellationResult.java); [BookingServiceImpl.java](TravelVie-ejb/src/java/com/antravel/booking/service/BookingServiceImpl.java) |

### Nhóm B — Hợp đồng

| Prompt | File chính |
|---|---|
| B1 — Tạo hợp đồng/hóa đơn từ mẫu | [DocumentService.java](TravelVie-ejb/src/java/com/antravel/document/service/DocumentService.java); [DocumentServiceImpl.java](TravelVie-ejb/src/java/com/antravel/document/service/DocumentServiceImpl.java); [DocumentView.java](TravelVie-ejb/src/java/com/antravel/document/service/DocumentView.java); [DocumentTextUtils.java](TravelVie-ejb/src/java/com/antravel/document/service/DocumentTextUtils.java); [TemplateService.java](TravelVie-ejb/src/java/com/antravel/document/service/TemplateService.java); [TemplateServiceImpl.java](TravelVie-ejb/src/java/com/antravel/document/service/TemplateServiceImpl.java); [seed_contract_template.sql](seed_contract_template.sql); [BK_InHoaDon.xhtml](TravelVie-war/web/BK_InHoaDon.xhtml) |
| B2 — Khách xem hợp đồng | [DocumentController.java](TravelVie-war/src/java/com/antravel/document/controller/DocumentController.java); [DC_HopDongCuaToi.xhtml](TravelVie-war/web/DC_HopDongCuaToi.xhtml); [DocumentServiceImpl.java](TravelVie-ejb/src/java/com/antravel/document/service/DocumentServiceImpl.java) |
| B3 — Kế toán quản lý hợp đồng | [DocumentController.java](TravelVie-war/src/java/com/antravel/document/controller/DocumentController.java); [DC_DSHopDong.xhtml](TravelVie-war/web/DC_DSHopDong.xhtml); [DocumentServiceImpl.java](TravelVie-ejb/src/java/com/antravel/document/service/DocumentServiceImpl.java) |

### Nhóm C — Thanh toán và giao dịch

| Prompt | File chính |
|---|---|
| C1 — Thanh toán online | [PaymentController.java](TravelVie-war/src/java/com/antravel/booking/controller/PaymentController.java); [PaymentCallbackServlet.java](TravelVie-war/src/java/com/antravel/booking/servlet/PaymentCallbackServlet.java); [PaymentService.java](TravelVie-ejb/src/java/com/antravel/finance/service/PaymentService.java); [PaymentServiceImpl.java](TravelVie-ejb/src/java/com/antravel/finance/service/PaymentServiceImpl.java); [PaymentView.java](TravelVie-ejb/src/java/com/antravel/finance/service/PaymentView.java); [BK_ThanhToan.xhtml](TravelVie-war/web/BK_ThanhToan.xhtml); [PAY_Gateway.xhtml](TravelVie-war/web/PAY_Gateway.xhtml); [BK_KetQuaThanhToan.xhtml](TravelVie-war/web/BK_KetQuaThanhToan.xhtml); [BK_GiaoDichCuaToi.xhtml](TravelVie-war/web/BK_GiaoDichCuaToi.xhtml); [web.xml](TravelVie-war/web/WEB-INF/web.xml); [PAYMENT_SETUP.md](PAYMENT_SETUP.md) |
| C2 — Điều hành ghi nhận tiền | [OperatorBookingController.java](TravelVie-war/src/java/com/antravel/booking/controller/OperatorBookingController.java); [PaymentController.java](TravelVie-war/src/java/com/antravel/booking/controller/PaymentController.java); [PaymentServiceImpl.java](TravelVie-ejb/src/java/com/antravel/finance/service/PaymentServiceImpl.java); [UI_BK_GhiNhanTT.xhtml](TravelVie-war/web/UI_BK_GhiNhanTT.xhtml) |
| C3 — Tra cứu thanh toán | [FinanceQueryService.java](TravelVie-ejb/src/java/com/antravel/finance/service/FinanceQueryService.java); [FinanceQueryServiceImpl.java](TravelVie-ejb/src/java/com/antravel/finance/service/FinanceQueryServiceImpl.java); [FinancePaymentView.java](TravelVie-ejb/src/java/com/antravel/finance/service/FinancePaymentView.java); [FinanceQueryController.java](TravelVie-war/src/java/com/antravel/finance/controller/FinanceQueryController.java); [FN_DonThanhToan.xhtml](TravelVie-war/web/FN_DonThanhToan.xhtml) |
| C4 — Đối chiếu sao kê | [ReconciliationService.java](TravelVie-ejb/src/java/com/antravel/finance/service/ReconciliationService.java); [ReconciliationServiceImpl.java](TravelVie-ejb/src/java/com/antravel/finance/service/ReconciliationServiceImpl.java); [ReconciliationView.java](TravelVie-ejb/src/java/com/antravel/finance/service/ReconciliationView.java); [CashController.java](TravelVie-war/src/java/com/antravel/finance/controller/CashController.java); [FN_DoiChieu.xhtml](TravelVie-war/web/FN_DoiChieu.xhtml) |
| C5 — Hậu kiểm/báo sai sót | [ReconciliationService.java](TravelVie-ejb/src/java/com/antravel/finance/service/ReconciliationService.java); [ReconciliationServiceImpl.java](TravelVie-ejb/src/java/com/antravel/finance/service/ReconciliationServiceImpl.java); [CashController.java](TravelVie-war/src/java/com/antravel/finance/controller/CashController.java); [FN_XacNhanThanhToan.xhtml](TravelVie-war/web/FN_XacNhanThanhToan.xhtml) |
| C6 — Giao dịch lỗi/treo | [PaymentExceptionController.java](TravelVie-war/src/java/com/antravel/finance/controller/PaymentExceptionController.java); [PaymentService.java](TravelVie-ejb/src/java/com/antravel/finance/service/PaymentService.java); [PaymentServiceImpl.java](TravelVie-ejb/src/java/com/antravel/finance/service/PaymentServiceImpl.java); [PaymentView.java](TravelVie-ejb/src/java/com/antravel/finance/service/PaymentView.java); [FN_GiaoDichLoi.xhtml](TravelVie-war/web/FN_GiaoDichLoi.xhtml) |
| C7 — Hoàn tiền | [RefundService.java](TravelVie-ejb/src/java/com/antravel/finance/service/RefundService.java); [RefundServiceImpl.java](TravelVie-ejb/src/java/com/antravel/finance/service/RefundServiceImpl.java); [RefundView.java](TravelVie-ejb/src/java/com/antravel/finance/service/RefundView.java); [RefundController.java](TravelVie-war/src/java/com/antravel/finance/controller/RefundController.java); [FN_HoanTien.xhtml](TravelVie-war/web/FN_HoanTien.xhtml) |
| C8 — Cấu hình chính sách hủy | [CancelPolicy.java](TravelVie-ejb/src/java/com/antravel/entity/CancelPolicy.java). Hiện không thấy trang `FN_ChinhSachHuy.xhtml`, form `UI_FN_CNChinhSach.xhtml` hoặc `CancelPolicyService`. |
| C9 — Sổ thu chi | [CashService.java](TravelVie-ejb/src/java/com/antravel/finance/service/CashService.java); [CashServiceImpl.java](TravelVie-ejb/src/java/com/antravel/finance/service/CashServiceImpl.java); [LedgerController.java](TravelVie-war/src/java/com/antravel/finance/controller/LedgerController.java); [FN_SoThuChi.xhtml](TravelVie-war/web/FN_SoThuChi.xhtml); [UI_FN_CNThuChi.xhtml](TravelVie-war/web/UI_FN_CNThuChi.xhtml) |
| C10 — Công nợ đối tác | [DebtService.java](TravelVie-ejb/src/java/com/antravel/finance/service/DebtService.java); [DebtServiceImpl.java](TravelVie-ejb/src/java/com/antravel/finance/service/DebtServiceImpl.java); [DebtView.java](TravelVie-ejb/src/java/com/antravel/finance/service/DebtView.java); [DebtController.java](TravelVie-war/src/java/com/antravel/finance/controller/DebtController.java); [FN_CongNo.xhtml](TravelVie-war/web/FN_CongNo.xhtml); [UI_FN_CNCongNo.xhtml](TravelVie-war/web/UI_FN_CNCongNo.xhtml) |

### Nhóm D — Thuế, hóa đơn, hoa hồng

| Prompt | File chính |
|---|---|
| D1 — Thuế suất | [TaxService.java](TravelVie-ejb/src/java/com/antravel/finance/service/TaxService.java); [TaxServiceImpl.java](TravelVie-ejb/src/java/com/antravel/finance/service/TaxServiceImpl.java); [TaxController.java](TravelVie-war/src/java/com/antravel/finance/controller/TaxController.java); [TaxRate.java](TravelVie-ejb/src/java/com/antravel/entity/TaxRate.java). Chưa thấy trang `FN_ThueSuat.xhtml` hoặc form thuế suất; controller hiện chưa có xử lý giao diện. |
| D2 — Hóa đơn điện tử | [DocumentService.java](TravelVie-ejb/src/java/com/antravel/document/service/DocumentService.java); [DocumentServiceImpl.java](TravelVie-ejb/src/java/com/antravel/document/service/DocumentServiceImpl.java); [DocumentController.java](TravelVie-war/src/java/com/antravel/document/controller/DocumentController.java); [DC_DSHoaDon.xhtml](TravelVie-war/web/DC_DSHoaDon.xhtml); [DocumentTextUtils.java](TravelVie-ejb/src/java/com/antravel/document/service/DocumentTextUtils.java) |
| D3 — Kê khai thuế tháng | [TaxService.java](TravelVie-ejb/src/java/com/antravel/finance/service/TaxService.java); [TaxServiceImpl.java](TravelVie-ejb/src/java/com/antravel/finance/service/TaxServiceImpl.java); [TaxDeclarationController.java](TravelVie-war/src/java/com/antravel/finance/controller/TaxDeclarationController.java); [FN_KeKhaiThue.xhtml](TravelVie-war/web/FN_KeKhaiThue.xhtml); [PeriodGuard.java](TravelVie-ejb/src/java/com/antravel/common/PeriodGuard.java) |
| D4 — Hoa hồng HDV | [PayoutService.java](TravelVie-ejb/src/java/com/antravel/finance/service/PayoutService.java); [PayoutServiceImpl.java](TravelVie-ejb/src/java/com/antravel/finance/service/PayoutServiceImpl.java); [CommissionView.java](TravelVie-ejb/src/java/com/antravel/finance/service/CommissionView.java); [PayoutController.java](TravelVie-war/src/java/com/antravel/finance/controller/PayoutController.java); [FN_HoaHong.xhtml](TravelVie-war/web/FN_HoaHong.xhtml). Trong source, service được đặt tên `PayoutService`, không phải `CommissionService`. |
| D5 — HDV xem hoa hồng/lịch sử | [GuideQueryService.java](TravelVie-ejb/src/java/com/antravel/tour/service/GuideQueryService.java); [GuideQueryServiceImpl.java](TravelVie-ejb/src/java/com/antravel/tour/service/GuideQueryServiceImpl.java); [GuideQueryView.java](TravelVie-ejb/src/java/com/antravel/tour/service/GuideQueryView.java); [GuideQueryController.java](TravelVie-war/src/java/com/antravel/tour/controller/GuideQueryController.java); [TR_HoaHongCuaToi.xhtml](TravelVie-war/web/TR_HoaHongCuaToi.xhtml); [TR_LichSuDanTour.xhtml](TravelVie-war/web/TR_LichSuDanTour.xhtml) |

### Nhóm E — Báo cáo

Các prompt E1–E4 dùng chung [ReportService.java](TravelVie-ejb/src/java/com/antravel/finance/service/ReportService.java), [ReportServiceImpl.java](TravelVie-ejb/src/java/com/antravel/finance/service/ReportServiceImpl.java), [ReportView.java](TravelVie-ejb/src/java/com/antravel/finance/service/ReportView.java), [ReportController.java](TravelVie-war/src/java/com/antravel/finance/controller/ReportController.java).

| Prompt | Trang |
|---|---|
| E1 — Tài chính/doanh thu | [FN_BaoCaoTaiChinh.xhtml](TravelVie-war/web/FN_BaoCaoTaiChinh.xhtml), [FN_BaoCaoDoanhThu.xhtml](TravelVie-war/web/FN_BaoCaoDoanhThu.xhtml) |
| E2 — Dashboard/chi tiết/đơn chờ | [RP_TongHop.xhtml](TravelVie-war/web/RP_TongHop.xhtml), [RP_ChiTietDatTour.xhtml](TravelVie-war/web/RP_ChiTietDatTour.xhtml), [RP_DonChoXuLy.xhtml](TravelVie-war/web/RP_DonChoXuLy.xhtml) |
| E3 — Theo tour/HDV/danh mục/độ trễ | [RP_TheoTour.xhtml](TravelVie-war/web/RP_TheoTour.xhtml), [RP_TheoHuongDanVien.xhtml](TravelVie-war/web/RP_TheoHuongDanVien.xhtml), [RP_TheoDanhMuc.xhtml](TravelVie-war/web/RP_TheoDanhMuc.xhtml), [RP_DoTre.xhtml](TravelVie-war/web/RP_DoTre.xhtml) |
| E4 — Doanh thu tour của người tạo | [RP_DoanhThuTourCuaToi.xhtml](TravelVie-war/web/RP_DoanhThuTourCuaToi.xhtml) |

### Nhóm F — Danh mục

| Prompt | File chính |
|---|---|
| F1 — Bảo hiểm du lịch | [InsuranceService.java](TravelVie-ejb/src/java/com/antravel/catalog/service/InsuranceService.java); [InsuranceServiceImpl.java](TravelVie-ejb/src/java/com/antravel/catalog/service/InsuranceServiceImpl.java); [InsuranceController.java](TravelVie-war/src/java/com/antravel/catalog/controller/InsuranceController.java); [DM_DSInsurance.xhtml](TravelVie-war/web/DM_DSInsurance.xhtml); [UI_DM_CNInsurance.xhtml](TravelVie-war/web/UI_DM_CNInsurance.xhtml); [UI_MenuCatalog.xhtml](TravelVie-war/web/WEB-INF/templates/UI_MenuCatalog.xhtml); [RoleAccess.java](TravelVie-war/src/java/com/antravel/common/RoleAccess.java) |
| F2 — Nhà hàng/dịch vụ ăn uống | [PlaceService.java](TravelVie-ejb/src/java/com/antravel/catalog/service/PlaceService.java); [PlaceServiceImpl.java](TravelVie-ejb/src/java/com/antravel/catalog/service/PlaceServiceImpl.java); [PlaceController.java](TravelVie-war/src/java/com/antravel/catalog/controller/PlaceController.java); [RestaurantController.java](TravelVie-war/src/java/com/antravel/catalog/controller/RestaurantController.java); [DM_DSRestaurant.xhtml](TravelVie-war/web/DM_DSRestaurant.xhtml); [UI_DM_CNRestaurant.xhtml](TravelVie-war/web/UI_DM_CNRestaurant.xhtml); [UI_MenuCatalog.xhtml](TravelVie-war/web/WEB-INF/templates/UI_MenuCatalog.xhtml); [RoleAccess.java](TravelVie-war/src/java/com/antravel/common/RoleAccess.java) |

## 4. Entity và dữ liệu dùng chung theo nghiệp vụ

- Đặt tour/đối chiếu/hoàn tiền/báo cáo: [Booking.java](TravelVie-ejb/src/java/com/antravel/entity/Booking.java), [Passenger.java](TravelVie-ejb/src/java/com/antravel/entity/Passenger.java), [Departure.java](TravelVie-ejb/src/java/com/antravel/entity/Departure.java), [Tour.java](TravelVie-ejb/src/java/com/antravel/entity/Tour.java), [CashEntry.java](TravelVie-ejb/src/java/com/antravel/entity/CashEntry.java).
- Hợp đồng/hóa đơn: [BookingDocument.java](TravelVie-ejb/src/java/com/antravel/entity/BookingDocument.java), [FormTemplate.java](TravelVie-ejb/src/java/com/antravel/entity/FormTemplate.java).
- Thuế: [TaxRate.java](TravelVie-ejb/src/java/com/antravel/entity/TaxRate.java), [TaxDeclaration.java](TravelVie-ejb/src/java/com/antravel/entity/TaxDeclaration.java).
- Công nợ/danh mục: [PartnerDebt.java](TravelVie-ejb/src/java/com/antravel/entity/PartnerDebt.java), [DmPartner.java](TravelVie-ejb/src/java/com/antravel/entity/DmPartner.java), [DmInsurance.java](TravelVie-ejb/src/java/com/antravel/entity/DmInsurance.java), [DmPlace.java](TravelVie-ejb/src/java/com/antravel/entity/DmPlace.java).
- Hoa hồng/HDV/báo cáo: [TripAssignment.java](TravelVie-ejb/src/java/com/antravel/entity/TripAssignment.java), [Attendance.java](TravelVie-ejb/src/java/com/antravel/entity/Attendance.java), [TourReview.java](TravelVie-ejb/src/java/com/antravel/entity/TourReview.java), [StopCheckin.java](TravelVie-ejb/src/java/com/antravel/entity/StopCheckin.java).
- Audit, thông báo, tài khoản: [AuditLog.java](TravelVie-ejb/src/java/com/antravel/entity/AuditLog.java), [Notification.java](TravelVie-ejb/src/java/com/antravel/entity/Notification.java), [UserAccount.java](TravelVie-ejb/src/java/com/antravel/entity/UserAccount.java).

Các báo cáo cũng dựa trên database views `vwBookingReport`, `vwDepartureSeat`, `vwPartnerDebt`, `vwDelayReport`, `vwSosReport`; chúng là đối tượng CSDL, không phải Java entity trong danh sách source trên.

## 5. Chưa tìm thấy hoặc cần hoàn thiện theo prompt

1. **C8:** entity `CancelPolicy` có mặt, nhưng không thấy màn hình cấu hình hoặc service chuyên biệt.
2. **D1:** `TaxService` có API thuế suất, nhưng `TaxController` chưa có xử lý và không thấy trang/form `FN_ThueSuat.xhtml` / `UI_FN_CNThueSuat.xhtml`.
3. **F2:** danh sách/form nhà hàng có mặt; UI bản đồ chọn tọa độ, bản đồ tổng hợp nhà hàng và preview bản đồ chưa thấy trong các file giao diện.
4. Các file được liệt kê là file chính để định vị từng luồng. Cần đọc implementation và kiểm thử trên môi trường có dữ liệu phù hợp trước khi kết luận mọi tiêu chí nghiệp vụ của prompt đã hoàn tất.
