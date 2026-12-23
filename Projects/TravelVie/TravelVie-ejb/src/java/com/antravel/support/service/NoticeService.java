//--------------------------- MAIN ---------------------------//
//  Filename	:	NoticeService.java
//  Purpose		:	Thông báo trong trang và thông báo đẩy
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

import com.antravel.entity.Notification;
import jakarta.ejb.Local;
import java.util.List;

/**
 * Thông báo trong trang và thông báo đẩy. Module: support. Được gọi bởi: Mọi
 * module (notifyUser, notifyDeparture).
 * Module khác chỉ gọi qua interface này, không truy cập bảng của module này
 * trực tiếp.
 * @author Project Team
 */
@Local
public interface NoticeService {

	/**
	 * Gửi thông báo cho một người, có đẩy ra thiết bị
	 * @author Project Team
	 * @param userId Mã người dùng
	 * @param noticeType Loại thông báo
	 * @param title Tiêu đề
	 * @param content Nội dung
	 */
	void notifyUser(Integer userId, String noticeType, String title,
			String content);

	/**
	 * Gửi thông báo cho cả đoàn, mỗi người một dòng
	 * @author Project Team
	 * @param departureId Mã chuyến
	 * @param senderId Mã người gửi
	 * @param noticeType Loại thông báo
	 * @param title Tiêu đề
	 * @param content Nội dung
	 */
	void notifyDeparture(Integer departureId, Integer senderId,
			String noticeType, String title, String content);

	/**
	 * Danh sách thông báo của một người
	 * @author Project Team
	 * @param userId Mã người dùng
	 * @param limit Số dòng tối đa
	 * @return Danh sách Notification
	 */
	List<Notification> findNotifications(Integer userId, int limit);

	/**
	 * Thông báo của chuyến dành riêng cho khách đã xác nhận đặt chuyến.
	 * @author Project Team
	 * @param departureId Mã chuyến
	 * @param userId Mã khách hàng
	 * @param limit Số dòng tối đa, từ 1 đến 100
	 * @return Danh sách thông báo mới nhất
	 */
	List<Notification> findDepartureNotifications(Integer departureId,
			Integer userId, int limit);

	/**
	 * Thông báo về các chuyến đã gửi cho một người, kể cả chuyến đã hủy hoặc
	 * đã kết thúc
	 * @author Project Team
	 * @param userId Mã người nhận
	 * @param limit Số dòng tối đa, từ 1 đến 100
	 * @return Danh sách thông báo mới nhất
	 */
	List<Notification> findTripNotifications(Integer userId, int limit);

	/**
	 * Số thông báo chưa đọc
	 * @author Project Team
	 * @param userId Mã người dùng
	 * @return Giá trị số
	 */
	long countUnread(Integer userId);

	/**
	 * Đánh dấu đã đọc
	 * @author Project Team
	 * @param userId Mã người dùng
	 * @param notificationId Mã thông báo
	 */
	void markRead(Integer userId, Integer notificationId);

	/**
	 * Lưu thiết bị cho phép thông báo đẩy
	 * @author Project Team
	 * @param userId Mã người dùng
	 * @param endpoint Địa chỉ đẩy của thiết bị
	 * @param publicKey Khóa công khai của thiết bị
	 * @param authKey Khóa xác thực của thiết bị
	 */
	void saveSubscription(Integer userId, String endpoint, String publicKey,
			String authKey);
}
