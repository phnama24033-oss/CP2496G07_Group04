//--------------------------- MAIN ---------------------------//
//  Filename	:	NoticeServiceImpl.java
//  Purpose		:	Cai dat NoticeService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:	14/12/2026
//  Content		:	Cài đặt notifyUser
//  ChangedSign	:
package com.antravel.support.service;

import com.antravel.booking.service.BookingService;
import com.antravel.common.AbstractService;
import com.antravel.common.IConstants;
import com.antravel.entity.Booking;
import com.antravel.entity.Notification;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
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
	public List<Notification> findNotifications(Integer userId, int limit) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Notification> findTripNotifications(Integer customerId,
			int limit) {
		validateLimit(limit);
		List<Integer> departureIds = bookingService.findByCustomer(customerId)
				.stream()
				.filter(booking -> IConstants.BOOKING_CONFIRMED.equals(
						booking.getStatus()))
				.map(Booking::getDepartureId)
				.filter(Objects::nonNull)
				.distinct()
				.toList();
		if (departureIds.isEmpty()) {
			return new ArrayList<Notification>();
		}
		return em.createQuery("SELECT n FROM Notification n "
				+ "WHERE n.userId = :customerId "
				+ "AND n.departureId IN :departureIds "
				+ "ORDER BY n.createdAt DESC, n.notificationId DESC",
				Notification.class)
				.setParameter("customerId", customerId)
				.setParameter("departureIds", departureIds)
				.setMaxResults(limit)
				.getResultList();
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
		// Implementation go here
		throw notImplemented();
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
