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
package com.antravel.support.service;

import com.antravel.entity.SupportMessage;
import com.antravel.entity.SupportRequest;
import jakarta.ejb.Local;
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
}
