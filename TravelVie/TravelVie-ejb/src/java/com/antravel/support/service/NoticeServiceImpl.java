//--------------------------- MAIN ---------------------------//
//  Filename	:	NoticeServiceImpl.java
//  Purpose		:	Cai dat NoticeService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:	27/12/2026
//  Content		:	Thêm nhắc nhở nội bộ của chuyến, cài đặt markRead
//  ChangedSign	:
package com.antravel.support.service;

import com.antravel.booking.service.BookingService;
import com.antravel.common.AbstractService;
import com.antravel.common.IConstants;
import com.antravel.entity.Booking;
import com.antravel.entity.Notification;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Cài đặt NoticeService. Người phụ trách module support viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class NoticeServiceImpl extends AbstractService
		implements NoticeService {

	@EJB
	private BookingService bookingService;

	private static final int CANCELLED_NOTICE_DAYS = 30;
	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");

	// Methods ---------------------------------------------------

	@Override
	public void notifyUser(Integer userId, String noticeType, String title,
			String content) {
		// Lưu thông báo trong trang; phần Web Push làm ở chức năng Thông báo đẩy
		Notification notice = new Notification();
		notice.setUserId(userId);
		notice.setNoticeType(noticeType);
		notice.setTitle(title);
		notice.setContent(content);
		em.persist(notice);
	}

	@Override
	public void notifyDeparture(Integer departureId, Integer senderId,
			String noticeType, String title, String content) {
		for (Integer userId : bookingService.findCustomerIds(departureId)) {
			Notification notice = new Notification();
			notice.setDepartureId(departureId);
			notice.setUserId(userId);
			notice.setSenderId(senderId);
			notice.setNoticeType(noticeType);
			notice.setTitle(title);
			notice.setContent(content);
			em.persist(notice);
		}
	}

	@Override
	public boolean remindOnce(Integer departureId, Integer userId,
			String noticeType, String title, String content) {
		check(departureId != null && userId != null,
				"Thiếu chuyến hoặc người nhận nhắc nhở.");
		Long count = em.createQuery("SELECT COUNT(n) FROM Notification n "
				+ "WHERE n.departureId = :departureId "
				+ "AND n.userId = :userId AND n.noticeType = :noticeType "
				+ "AND n.title = :title", Long.class)
				.setParameter("departureId", departureId)
				.setParameter("userId", userId)
				.setParameter("noticeType", noticeType)
				.setParameter("title", title)
				.getSingleResult();
		if (count > 0) {
			return false;
		}
		Notification notice = new Notification();
		notice.setDepartureId(departureId);
		notice.setUserId(userId);
		notice.setNoticeType(noticeType);
		notice.setTitle(title);
		notice.setContent(content);
		notice.setCreatedAt(LocalDateTime.now(BUSINESS_ZONE));
		em.persist(notice);
		return true;
	}

	@Override
	public void closeReminders(Integer departureId, String noticeType,
			List<String> titles) {
		if (titles.isEmpty()) {
			return;
		}
		em.createQuery("UPDATE Notification n SET n.readAt = :now "
				+ "WHERE n.departureId = :departureId "
				+ "AND n.noticeType = :noticeType "
				+ "AND n.title IN :titles AND n.readAt IS NULL")
				.setParameter("now", LocalDateTime.now(BUSINESS_ZONE))
				.setParameter("departureId", departureId)
				.setParameter("noticeType", noticeType)
				.setParameter("titles", titles)
				.executeUpdate();
	}

	@Override
	public List<Notification> findOpenReminders(Integer userId,
			String noticeType, int limit) {
		validateLimit(limit);
		return em.createQuery("SELECT n FROM Notification n "
				+ "WHERE n.userId = :userId AND n.noticeType = :noticeType "
				+ "AND n.readAt IS NULL AND n.departureId IN "
				+ "(SELECT d.departureId FROM Departure d "
				+ "WHERE d.status = :running) "
				+ "ORDER BY n.createdAt DESC, n.notificationId DESC",
				Notification.class)
				.setParameter("userId", userId)
				.setParameter("noticeType", noticeType)
				.setParameter("running", IConstants.DEPARTURE_RUNNING)
				.setMaxResults(limit)
				.getResultList();
	}

	@Override
	public List<Notification> findNotifications(Integer userId, int limit) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Notification> findTripNotifications(Integer customerId,
			int limit) {
		validateLimit(limit);
		List<Booking> bookings = bookingService.findByCustomer(customerId);
		List<Integer> confirmedIds = departureIds(bookings,
				IConstants.BOOKING_CONFIRMED);
		List<Integer> cancelledIds = departureIds(bookings,
				IConstants.BOOKING_CANCELLED);
		if (confirmedIds.isEmpty() && cancelledIds.isEmpty()) {
			return new ArrayList<Notification>();
		}
		// Danh sách rỗng làm IN sai cú pháp SQL nên thay bằng mã không có thật
		return em.createQuery("SELECT n FROM Notification n "
				+ "WHERE n.userId = :customerId "
				+ "AND (n.departureId IN :confirmedIds "
				+ "OR (n.departureId IN :cancelledIds "
				+ "AND n.createdAt >= :since)) "
				+ "ORDER BY n.createdAt DESC, n.notificationId DESC",
				Notification.class)
				.setParameter("customerId", customerId)
				.setParameter("confirmedIds", confirmedIds.isEmpty()
						? List.of(-1) : confirmedIds)
				.setParameter("cancelledIds", cancelledIds.isEmpty()
						? List.of(-1) : cancelledIds)
				.setParameter("since", LocalDateTime.now(BUSINESS_ZONE)
						.minusDays(CANCELLED_NOTICE_DAYS))
				.setMaxResults(limit)
				.getResultList();
	}

	/**
	 * Lấy mã chuyến của các đơn theo trạng thái.
	 * @param bookings Đơn của khách
	 * @param status Trạng thái đơn
	 * @return Danh sách mã chuyến không trùng
	 */
	private List<Integer> departureIds(List<Booking> bookings,
			String status) {
		return bookings.stream()
				.filter(booking -> status.equals(booking.getStatus()))
				.map(Booking::getDepartureId)
				.filter(Objects::nonNull)
				.distinct()
				.toList();
	}

	@Override
	public List<Notification> findDepartureNotifications(
			Integer departureId, Integer customerId, int limit) {
		validateLimit(limit);
		check(bookingService.hasConfirmedBooking(customerId, departureId),
				"Bạn không có quyền xem thông báo của chuyến này.");
		return em.createQuery("SELECT n FROM Notification n "
				+ "WHERE n.userId = :customerId "
				+ "AND n.departureId = :departureId "
				+ "ORDER BY n.createdAt DESC, n.notificationId DESC",
				Notification.class)
				.setParameter("customerId", customerId)
				.setParameter("departureId", departureId)
				.setMaxResults(limit)
				.getResultList();
	}

	@Override
	public long countUnread(Integer userId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void markRead(Integer userId, Integer notificationId) {
		Notification notice = notificationId == null ? null
				: em.find(Notification.class, notificationId);
		check(notice != null && userId != null
				&& userId.equals(notice.getUserId()),
				"Không tìm thấy thông báo.");
		if (notice.getReadAt() == null) {
			notice.setReadAt(LocalDateTime.now(BUSINESS_ZONE));
		}
	}

	@Override
	public void saveSubscription(Integer userId, String endpoint,
			String publicKey, String authKey) {
		// Implementation go here
		throw notImplemented();
	}

	private void validateLimit(int limit) {
		check(limit > 0 && limit <= 100,
				"Giới hạn thông báo phải nằm trong khoảng 1 đến 100.");
	}
}
