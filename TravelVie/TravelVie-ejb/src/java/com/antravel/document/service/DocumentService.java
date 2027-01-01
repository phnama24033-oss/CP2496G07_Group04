//--------------------------- MAIN ---------------------------//
//  Filename	:	DocumentService.java
//  Purpose		:	Hợp đồng, hóa đơn điện tử, gửi email
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.document.service;

import com.antravel.entity.BookingDocument;
import jakarta.ejb.Local;
import java.util.Map;
import java.util.List;
import java.time.LocalDateTime;
import java.time.LocalDate;

/**
 * Hợp đồng, hóa đơn điện tử, gửi email. Module: document. Được gọi bởi: Module
 * booking (createContract, sendMail).
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface DocumentService {

	/**
	 * Tự tạo hợp đồng từ mẫu đang bật khi đơn được xác nhận
	 * @author Project Team
	 * @param bookingId Mã đơn đặt tour
	 * @return BookingDocument tương ứng
	 */
	BookingDocument createContract(Integer bookingId);

	/**
	 * Phát hành hợp đồng cho đơn đã xác nhận, không tạo trùng.
	 */
	BookingDocument issueContract(Integer bookingId);

	void cancelDocumentsForBooking(Integer bookingId, Integer actorId,
			String reason);

	/**
	 * Xuất hóa đơn điện tử
	 * @author Project Team
	 * @param bookingId Mã đơn đặt tour
	 * @return BookingDocument tương ứng
	 */
	BookingDocument createInvoice(Integer bookingId);

	/**
	 * Phát hành hóa đơn, không tạo trùng hóa đơn cho cùng một đơn.
	 * @param bookingId Mã đơn đặt tour
	 * @return Hóa đơn đã phát hành
	 */
	BookingDocument issueInvoice(Integer bookingId);

	/**
	 * Chứng từ của một đơn
	 * @author Project Team
	 * @param bookingId Mã đơn đặt tour
	 * @return Danh sách BookingDocument
	 */
	List<BookingDocument> findDocuments(Integer bookingId);

	/**
	 * Đánh dấu hợp đồng đã ký
	 * @author Project Team
	 * @param documentId Mã chứng từ
	 * @param accountantId Mã kế toán
	 */
	void markSigned(Integer documentId, Integer accountantId);

	/**
	 * Hủy chứng từ
	 * @author Project Team
	 * @param documentId Mã chứng từ
	 * @param accountantId Mã kế toán
	 */
	void cancelDocument(Integer documentId, Integer accountantId);

	/**
	 * Gửi email theo mẫu cho khách
	 * @author Project Team
	 * @param templateType Loại biểu mẫu
	 * @param bookingId Mã đơn đặt tour
	 */
	void sendMail(String templateType, Integer bookingId);

	/**
	 * Gửi email nhưng không ném lỗi, để việc đặt, hủy, hoàn tiền không bị
	 * hoàn tác khi thiếu mẫu hoặc chưa cấu hình SMTP.
	 * @return true nếu đã gửi
	 */
	boolean trySendMail(String templateType, Integer bookingId);

	/**
	 * Gửi mẫu hoàn tiền với số tiền thực tế đã được thanh toán hoàn.
	 * @param bookingId Mã đơn đặt tour
	 * @param refundAmount Số tiền hoàn thực tế
	 * @return true nếu gửi thành công
	 */
	boolean trySendRefundMail(Integer bookingId,
			java.math.BigDecimal refundAmount);

	/**
	 * Gửi email tiếp nhận hoặc cập nhật trạng thái yêu cầu đặt gói sự kiện.
	 * @param requestId Mã yêu cầu sự kiện
	 * @return true nếu email được gửi
	 */
	boolean trySendEventPackageRequestMail(Integer requestId);

	/**
	 * Tạo bản xem trước hợp đồng dự thảo cho khách sở hữu yêu cầu đã xác nhận.
	 * Nội dung không được lưu vào cơ sở dữ liệu.
	 * @param requestId Mã yêu cầu sự kiện
	 * @param customerId Mã khách hàng đang đăng nhập
	 * @return Nội dung hợp đồng đã điền dữ liệu
	 */
	String previewEventPackageContract(Integer requestId, Integer customerId);

	// [LIÊN KẾT CHỨC NĂNG - LOAN] Timer gọi hai API này; phần gửi email dùng
	// mẫu, thông tin booking/chuyến và AuditLog để tránh gửi lặp.
	List<Integer> findDepartureReminderBookingIds();

	void sendDepartureReminder(Integer bookingId);

	/**
	 * Điền mẫu bằng các trường được hệ thống cung cấp.
	 * Nếu còn placeholder chưa thay thế thì ném BusinessException.
	 */
	String render(String template, Map<String, String> fields);

	List<DocumentView.CustomerContractRow> findContractsByCustomer(
			Integer customerId, String status, String searchText,
			int first, int pageSize);

	long countContractsByCustomer(Integer customerId, String status,
			String searchText);

	DocumentView.CustomerContractDetail getContract(
			Integer documentId, Integer customerId);

	List<DocumentView.ManagementContractRow> searchContracts(
			Integer userId, String status, LocalDate fromDate,
			LocalDate toDate, String searchText, int first, int pageSize,
			String sortField, boolean ascending);

	long countContracts(Integer userId, String status, LocalDate fromDate,
			LocalDate toDate, String searchText);

	Map<String, Long> countContractsByStatus(Integer userId);

	DocumentView.ManagementContractDetail getManagementDetail(
			Integer documentId, Integer userId);

	void cancelContract(Integer documentId, Integer accountantId,
			String reason);

	List<DocumentView.InvoiceRow> searchInvoices(Integer accountantId,
			String status, LocalDate fromDate, LocalDate toDate,
			String searchText);

	BookingDocument cancelInvoice(Integer documentId,
			Integer accountantId, String reason);

	BookingDocument reissueInvoice(Integer documentId,
			Integer accountantId);
}
