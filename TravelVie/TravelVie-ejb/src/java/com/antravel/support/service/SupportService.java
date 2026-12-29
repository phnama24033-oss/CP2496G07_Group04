//--------------------------- MAIN ---------------------------//
//  Filename	:	SupportService.java
//  Purpose		:	Chat với nhân viên điều hành
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
//--------------------------- EDIT ---------------------------//
//  Editor		:	Project Team
//  Edit date	:	24/12/2026
//  Content		:	Thêm chat khách vãng lai
//  ChangedSign	:	@guestchat
package com.antravel.support.service;

import com.antravel.entity.SupportMessage;
import com.antravel.entity.SupportRequest;
import jakarta.ejb.Local;
import java.util.Collection;
import java.util.List;

/**
 * Chat với nhân viên điều hành. Module: support. Được gọi bởi: Controller của
 * Loan; SosService.
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface SupportService {

	/**
	 * Cuộc chat chưa đóng của khách, không tạo mới
	 * @author Project Team
	 * @param customerId Mã khách hàng
	 * @return SupportRequest hoặc null
	 */
	SupportRequest findOpenChat(Integer customerId);

	/**
	 * Mở hoặc lấy lại cuộc chat của khách
	 * @author Project Team
	 * @param customerId Mã khách hàng
	 * @return SupportRequest tương ứng
	 */
	SupportRequest openChat(Integer customerId);

	/**
	 * Gửi tin nhắn và báo cho người nhận
	 * @author Project Team
	 * @param requestId Mã cuộc chat
	 * @param senderId Mã người gửi
	 * @param content Nội dung
	 * @return SupportMessage tương ứng
	 */
	SupportMessage sendMessage(Integer requestId, Integer senderId,
			String content);

	/**
	 * Gửi ảnh hoặc vị trí
	 * @author Project Team
	 * @param requestId Mã cuộc chat
	 * @param senderId Mã người gửi
	 * @param messageType IMAGE hoặc LOCATION
	 * @param content Tên file ảnh hoặc "vĩ độ,kinh độ"
	 * @return SupportMessage tương ứng
	 */
	SupportMessage sendAttachment(Integer requestId, Integer senderId,
			String messageType, String content);

	/**
	 * Lấy một tin nhắn, có kiểm tra quyền
	 * @author Project Team
	 * @param messageId Mã tin nhắn
	 * @param userId Mã người dùng
	 * @return SupportMessage tương ứng
	 */
	SupportMessage findMessage(Long messageId, Integer userId);

	/**
	 * Đọc tin nhắn, có kiểm tra quyền vào phòng
	 * @author Project Team
	 * @param requestId Mã cuộc chat
	 * @param userId Mã người dùng
	 * @param limit Số dòng tối đa
	 * @return Danh sách SupportMessage
	 */
	List<SupportMessage> findMessages(Integer requestId, Integer userId,
			int limit);

	/**
	 * Danh sách cuộc chat nhân viên được xem
	 * @author Project Team
	 * @param staffId Mã nhân viên
	 * @return Danh sách SupportRequest
	 */
	List<SupportRequest> findRequests(Integer staffId);

	/**
	 * Nhân viên nhận xử lý cuộc chat
	 * @author Project Team
	 * @param requestId Mã cuộc chat
	 * @param staffId Mã nhân viên
	 */
	void takeRequest(Integer requestId, Integer staffId);

	/**
	 * Đóng cuộc chat
	 * @author Project Team
	 * @param requestId Mã cuộc chat
	 * @param staffId Mã nhân viên
	 */
	void closeRequest(Integer requestId, Integer staffId);

	/**
	 * Tin nhắn của mọi phiên chat cùng một khách
	 * @author Project Team
	 */
	List<SupportMessage> findHistory(Integer requestId, Integer userId,
			int limit);

	/**
	 * Phiên chat mới nhất của khách, kể cả đã đóng
	 * @author Project Team
	 */
	SupportRequest findLastChat(Integer customerId);

	/**
	 * Người phụ trách phiên gần nhất của khách này
	 * @author Project Team
	 */
	Integer findLastAssignee(Integer requestId);

	/**
	 * Các phiên đã đóng mà nhân viên được xem
	 * @author Project Team
	 */
	List<SupportRequest> findClosedRequests(Integer staffId);

	/**
	 * Đóng các phiên không có tin nhắn mới trong khoảng thời gian cho trước
	 * @author Project Team
	 * @param idleMinutes Số phút không hoạt động
	 * @return Các phiên vừa đóng
	 */
	List<SupportRequest> closeIdle(int idleMinutes);

	/**
	 * Trả về hàng chờ các phiên mà người phụ trách offline và khách chưa được trả lời
	 * @author Project Team
	 * @param onlineIds Mã những người đang online
	 * @param waitMinutes Số phút khách đã chờ
	 * @return Các phiên vừa được trả về hàng chờ
	 */
	List<SupportRequest> releaseUnanswered(Collection<Integer> onlineIds,
			int waitMinutes);

	/**
	 * Tạo phiên chat cho khách chưa đăng nhập
	 * @author Project Team
	 * @param guestName Tên khách
	 * @param phone Số điện thoại, có thể để trống
	 * @return SupportRequest thuộc tài khoản khách vãng lai
	 */
	SupportRequest openGuestChat(String guestName, String phone);

	/**
	 * Phiên chat của khách vãng lai theo mã
	 * @author Project Team
	 * @param requestId Mã cuộc chat
	 * @return SupportRequest hoặc null nếu không phải phiên vãng lai
	 */
	SupportRequest findGuestChat(Integer requestId);

	/**
	 * Tên và số điện thoại khách vãng lai đã khai
	 * @author Project Team
	 * @param requestId Mã cuộc chat
	 * @return Chuỗi "tên - số điện thoại"
	 */
	String findGuestLabel(Integer requestId);

	/**
	 * Trả lời tự động khi chưa có nhân viên trả lời khách
	 * @author Project Team
	 * @param requestId Mã cuộc chat
	 * @param question Tin khách vừa gửi
	 * @return Tin tự động, hoặc null nếu không cần trả lời
	 */
	SupportMessage autoReply(Integer requestId, String question);

	/**
	 * Chuyển phiên vãng lai vào tài khoản khách sau khi khách xác nhận
	 * @author Project Team
	 * @param requestId Mã phiên lấy từ cookie đã kiểm tra chữ ký
	 * @param customerId Mã khách hàng đang đăng nhập
	 */
	void claimGuestChat(Integer requestId, Integer customerId);
}
