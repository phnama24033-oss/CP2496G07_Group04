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
import com.antravel.entity.Notification;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.util.List;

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
}
