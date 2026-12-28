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
//--------------------------- EDIT ---------------------------//
//  Editor		:	Project Team
//  Edit date	:	26/12/2026
//  Content		:	Thêm các hàm cho thông báo đẩy
//  ChangedSign	:	@webpush
package com.antravel.support.service;

import com.antravel.entity.Notification;
import jakarta.ejb.Local;
import java.util.List;
import java.util.Set;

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
	 * Lưu nhắc nhở nội bộ của một chuyến cho một người, mỗi tiêu đề chỉ lưu
	 * một lần. Người gọi phải khóa chuyến để hai lần chạy không cùng lưu.
	 * @param departureId Mã chuyến
	 * @param userId Người nhận
	 * @param noticeType Loại thông báo
	 * @param title Tiêu đề, cố định theo việc cần nhắc
	 * @param content Nội dung
	 * @return true nếu vừa lưu mới, false nếu đã nhắc trước đó
	 */
	boolean remindOnce(Integer departureId, Integer userId,
			String noticeType, String title, String content);

	/**
	 * Đánh dấu đã đọc các nhắc nhở của chuyến khi việc cần nhắc đã xong.
	 * @param departureId Mã chuyến
	 * @param noticeType Loại thông báo
	 * @param titles Tiêu đề các nhắc nhở
	 */
	void closeReminders(Integer departureId, String noticeType,
			List<String> titles);

	/**
	 * Nhắc nhở chưa đọc thuộc các chuyến đang chạy của một người.
	 * @param userId Người nhận
	 * @param noticeType Loại thông báo
	 * @param limit Số dòng tối đa
	 * @return Danh sách mới nhất trước
	 */
	List<Notification> findOpenReminders(Integer userId, String noticeType,
			int limit);

	/**
	 * Danh sách thông báo của một người
	 * @author Project Team
	 * @param userId Mã người dùng
	 * @param limit Số dòng tối đa
	 * @return Danh sách Notification
	 */
	List<Notification> findNotifications(Integer userId, int limit);

	/**
	 * Thông báo của các chuyến khách đã xác nhận đặt, kèm thông báo trong
	 * 30 ngày gần nhất của chuyến có đơn đã hủy.
	 * @param customerId Mã khách hàng
	 * @param limit Số dòng tối đa
	 * @return Danh sách thông báo chuyến
	 */
	List<Notification> findTripNotifications(Integer customerId, int limit);

	/**
	 * Thông báo của một chuyến mà khách đã xác nhận đặt.
	 * @param departureId Mã chuyến
	 * @param customerId Mã khách hàng
	 * @param limit Số dòng tối đa
	 * @return Danh sách thông báo chuyến
	 */
	List<Notification> findDepartureNotifications(Integer departureId,
			Integer customerId, int limit);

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

	/**
	 * Hủy đăng ký thiết bị của chính người dùng
	 * @author Project Team
	 * @param userId Mã người dùng
	 * @param endpoint Địa chỉ đẩy của thiết bị
	 */
	void removeSubscription(Integer userId, String endpoint);

	/** @return Khóa công khai VAPID, null nếu máy chủ chưa cấu hình */
	String findPushKey();

	/**
	 * Các loại thông báo đẩy người dùng đã tắt
	 * @author Project Team
	 * @param userId Mã người dùng
	 * @return Tập loại thông báo
	 */
	Set<String> findMutedTypes(Integer userId);

	/**
	 * Lưu lại toàn bộ loại đã tắt. SOS không tắt được.
	 * @author Project Team
	 * @param userId Mã người dùng
	 * @param mutedList Các loại cần tắt
	 */
	void saveMutedTypes(Integer userId, List<String> mutedList);

	/**
	 * Thông báo kèm trang cần mở khi người nhận nhấn vào
	 * @author Project Team
	 * @param userId Mã người dùng
	 * @param noticeType Loại thông báo
	 * @param title Tiêu đề
	 * @param content Nội dung
	 * @param linkPath Đường dẫn trong ứng dụng, bắt đầu bằng /
	 */
	void notifyWithLink(Integer userId, String noticeType, String title,
			String content, String linkPath);

	/**
	 * Lưu một tin nhắn giữa hướng dẫn viên và người quản lý chuyến. Người gọi
	 * phải kiểm tra quyền của hai bên trước.
	 * @param departureId Mã chuyến
	 * @param senderId Người gửi
	 * @param receiverId Người nhận
	 * @param title Tiêu đề
	 * @param content Nội dung
	 * @param linkPath Trang mở khi người nhận nhấn vào thông báo đẩy
	 */
	void sendTripMessage(Integer departureId, Integer senderId,
			Integer receiverId, String title, String content,
			String linkPath);

	/**
	 * Tin nhắn của một hướng dẫn viên trong một chuyến.
	 * @param departureId Mã chuyến
	 * @param guideId Mã hướng dẫn viên
	 * @param limit Số tin mới nhất cần lấy
	 * @return Danh sách theo thứ tự gửi
	 */
	List<Notification> findTripMessages(Integer departureId, Integer guideId,
			int limit);

	/**
	 * Đánh dấu đã đọc các tin gửi đến một phía của cuộc trò chuyện.
	 * @param departureId Mã chuyến
	 * @param guideId Mã hướng dẫn viên
	 * @param byGuide true nếu hướng dẫn viên đọc, false nếu người quản lý đọc
	 */
	void readTripMessages(Integer departureId, Integer guideId,
			boolean byGuide);

	/**
	 * Tin nhắn chưa đọc của các chuyến, gồm cả hai chiều.
	 * @param departureIds Mã các chuyến
	 * @return Danh sách tin nhắn
	 */
	List<Notification> findUnreadTripMessages(List<Integer> departureIds);
}
