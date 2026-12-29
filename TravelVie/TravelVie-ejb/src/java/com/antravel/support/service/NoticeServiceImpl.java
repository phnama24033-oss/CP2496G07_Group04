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
//--------------------------- EDIT ---------------------------//
//  Editor		:	Project Team
//  Edit date	:	26/12/2026
//  Content		:	Cài đặt đăng ký thiết bị và bật/tắt loại thông báo
//  ChangedSign	:	@webpush
package com.antravel.support.service;

import com.antravel.booking.service.BookingService;
import com.antravel.common.AbstractService;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.entity.Booking;
import com.antravel.entity.Notification;
import com.antravel.entity.PushSubscription;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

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
		// @webpush: PushDispatcher sẽ đẩy dòng này ra thiết bị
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
		List<PushSubscription> deviceList = null;
		PushSubscription device = null;

		check(userId != null, "Bạn cần đăng nhập.");
		check(endpoint != null && endpoint.length() <= 500
				&& WebPushClient.isAllowed(endpoint),
				"Địa chỉ nhận thông báo không hợp lệ.");
		check(publicKey != null && publicKey.matches("[A-Za-z0-9_-]{80,100}")
				&& authKey != null
				&& authKey.matches("[A-Za-z0-9_-]{16,40}"),
				"Khóa của thiết bị không hợp lệ.");
		deviceList = findDevices(endpoint);
		// Một thiết bị chỉ thuộc về người đăng nhập gần nhất
		device = deviceList.isEmpty()
				? new PushSubscription() : deviceList.get(0);
		device.setUserId(userId);
		device.setEndpoint(endpoint);
		device.setPublicKey(publicKey);
		device.setAuthKey(authKey);
		if (deviceList.isEmpty()) {
			em.persist(device);
		}
	}

	@Override
	public void removeSubscription(Integer userId, String endpoint) {
		for (PushSubscription device : findDevices(endpoint)) {
			if (device.getUserId().equals(userId)) {
				em.remove(device);
			}
		}
	}

	@Override
	public String findPushKey() {
		return WebPushClient.findPublicKey();
	}

	@Override
	public Set<String> findMutedTypes(Integer userId) {
		try {
			return PushMuteStore.find(userId);
		} catch (IOException e) {
			throw new BusinessException(
					"Không đọc được cài đặt thông báo.");
		}
	}

	@Override
	public void saveMutedTypes(Integer userId, List<String> mutedList) {
		check(userId != null, "Bạn cần đăng nhập.");
		check(!mutedList.contains(IConstants.NOTICE_SOS),
				"Không thể tắt thông báo SOS.");
		try {
			PushMuteStore.save(userId, new HashSet<String>(mutedList));
		} catch (IOException e) {
			throw new BusinessException(
					"Không lưu được cài đặt thông báo.");
		}
	}

	@Override
	public void notifyWithLink(Integer userId, String noticeType,
			String title, String content, String linkPath) {
		Notification notice = new Notification();

		notice.setUserId(userId);
		// CSDL không có loại EVENT nên lưu GENERAL
		notice.setNoticeType(IConstants.NOTICE_EVENT.equals(noticeType)
				? IConstants.NOTICE_GENERAL : noticeType);
		notice.setTitle(title);
		notice.setContent(content);
		em.persist(notice);
		em.flush();
		PushMemory.addEventLink(notice.getNotificationId(), linkPath);
	}

	@Override
	public void sendTripMessage(Integer departureId, Integer senderId,
			Integer receiverId, String title, String content,
			String linkPath) {
		check(departureId != null && senderId != null && receiverId != null,
				"Thiếu chuyến hoặc người nhận tin nhắn.");
		Notification notice = new Notification();
		notice.setDepartureId(departureId);
		notice.setUserId(receiverId);
		notice.setSenderId(senderId);
		notice.setNoticeType(IConstants.NOTICE_CHAT);
		notice.setTitle(title);
		notice.setContent(content);
		notice.setCreatedAt(LocalDateTime.now(BUSINESS_ZONE));
		em.persist(notice);
		em.flush();
		// Trang mặc định của loại CHAT là khung chat với khách, không phải đây
		PushMemory.addEventLink(notice.getNotificationId(), linkPath);
	}

	@Override
	public List<Notification> findTripMessages(Integer departureId,
			Integer guideId, int limit) {
		validateLimit(limit);
		List<Notification> result = new ArrayList<Notification>(
				em.createQuery("SELECT n FROM Notification n "
				+ "WHERE n.departureId = :departureId "
				+ "AND n.noticeType = :chat AND n.senderId IS NOT NULL "
				+ "AND (n.senderId = :guideId OR n.userId = :guideId) "
				+ "ORDER BY n.notificationId DESC", Notification.class)
				.setParameter("departureId", departureId)
				.setParameter("chat", IConstants.NOTICE_CHAT)
				.setParameter("guideId", guideId)
				.setMaxResults(limit)
				.getResultList());
		Collections.reverse(result);
		return result;
	}

	@Override
	public void readTripMessages(Integer departureId, Integer guideId,
			boolean byGuide) {
		em.createQuery("UPDATE Notification n SET n.readAt = :now "
				+ "WHERE n.departureId = :departureId "
				+ "AND n.noticeType = :chat AND n.senderId IS NOT NULL "
				+ "AND n.readAt IS NULL AND "
				+ (byGuide ? "n.userId" : "n.senderId") + " = :guideId")
				.setParameter("now", LocalDateTime.now(BUSINESS_ZONE))
				.setParameter("departureId", departureId)
				.setParameter("chat", IConstants.NOTICE_CHAT)
				.setParameter("guideId", guideId)
				.executeUpdate();
	}

	@Override
	public List<Notification> findUnreadTripMessages(
			List<Integer> departureIds) {
		if (departureIds.isEmpty()) {
			return new ArrayList<Notification>();
		}
		return em.createQuery("SELECT n FROM Notification n "
				+ "WHERE n.departureId IN :departureIds "
				+ "AND n.noticeType = :chat AND n.senderId IS NOT NULL "
				+ "AND n.readAt IS NULL", Notification.class)
				.setParameter("departureIds", departureIds)
				.setParameter("chat", IConstants.NOTICE_CHAT)
				.getResultList();
	}

	private List<PushSubscription> findDevices(String endpoint) {
		return em.createQuery("SELECT s FROM PushSubscription s "
				+ "WHERE s.endpoint = :endpoint", PushSubscription.class)
				.setParameter("endpoint", endpoint)
				.getResultList();
	}

	private void validateLimit(int limit) {
		check(limit > 0 && limit <= 100,
				"Giới hạn thông báo phải nằm trong khoảng 1 đến 100.");
	}
}
