//--------------------------- MAIN ---------------------------//
//  Filename	:	PushQueue.java
//  Purpose		:	Lay thong bao chua day va xoa dang ky het han
//  Create date	:	26/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.support.service;

import com.antravel.common.AbstractService;
import com.antravel.common.IConstants;
import com.antravel.entity.Notification;
import com.antravel.entity.PushSubscription;
import com.antravel.entity.UserAccount;
import jakarta.ejb.Stateless;
import jakarta.json.Json;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Hàng chờ thông báo đẩy dựa trên bảng Notification. Nhờ vậy mọi module tạo
 * thông báo đều được đẩy, kể cả module không gọi NoticeService.
 * @author Project Team
 */
@Stateless
public class PushQueue extends AbstractService {

	private static final Logger LOG =
			Logger.getLogger(PushQueue.class.getName());
	// Không đẩy thông báo quá cũ sau khi máy chủ ngừng hoạt động
	private static final int MAX_AGE_HOURS = 1;

	// Methods ---------------------------------------------------

	/**
	 * Lấy các thông báo mới, SOS trước, và đánh dấu đã xử lý.
	 * @author Project Team
	 * @return Danh sách cần gửi tới thiết bị
	 */
	public List<PushMessage> takePending() {
		List<PushMessage> resultList = new ArrayList<PushMessage>();
		LocalDateTime since =
				LocalDateTime.now().minusHours(MAX_AGE_HOURS);
		List<Integer> recentList = null;
		List<Notification> pendingList = new ArrayList<Notification>();

		if (since.isBefore(PushMemory.getStartTime())) {
			since = PushMemory.getStartTime();
		}
		recentList = em.createQuery("SELECT n.notificationId "
				+ "FROM Notification n WHERE n.createdAt >= :since "
				+ "ORDER BY n.notificationId", Integer.class)
				.setParameter("since", since)
				.getResultList();
		PushMemory.keepOnly(recentList);
		for (Integer id : recentList) {
			if (PushMemory.markSent(id)) {
				Notification notice = em.find(Notification.class, id);

				if (notice != null) {
					pendingList.add(notice);
				}
			}
		}
		// SOS xếp trước các loại khác
		pendingList.sort(Comparator.comparing(notice ->
				!IConstants.NOTICE_SOS.equals(notice.getNoticeType())));
		for (Notification notice : pendingList) {
			addMessages(notice, resultList);
		}
		return resultList;
	}

	/**
	 * Xóa các đăng ký mà dịch vụ push báo không còn tồn tại.
	 * @author Project Team
	 * @param idList Mã đăng ký
	 */
	public void removeExpired(List<Integer> idList) {
		if (!idList.isEmpty()) {
			em.createQuery("DELETE FROM PushSubscription s "
					+ "WHERE s.subscriptionId IN :idList")
					.setParameter("idList", idList)
					.executeUpdate();
		}
	}

	private void addMessages(Notification notice,
			List<PushMessage> resultList) {
		UserAccount user = null;
		List<PushSubscription> deviceList = null;
		boolean urgent = IConstants.NOTICE_SOS.equals(notice.getNoticeType());
		String payload = null;

		if (notice.getUserId() == null) {
			return;
		}
		user = em.find(UserAccount.class, notice.getUserId());
		if (user == null || !IConstants.USER_ACTIVE.equals(user.getStatus())
				|| (!urgent && isMuted(notice))) {
			return;
		}
		deviceList = em.createQuery("SELECT s FROM PushSubscription s "
				+ "WHERE s.userId = :userId", PushSubscription.class)
				.setParameter("userId", user.getUserId())
				.getResultList();
		payload = createPayload(notice, user.getRoleName(), urgent);
		for (PushSubscription device : deviceList) {
			resultList.add(new PushMessage(device.getSubscriptionId(),
					device.getEndpoint(), device.getPublicKey(),
					device.getAuthKey(), payload, urgent));
		}
	}

	/** Không đọc được file thì vẫn gửi, tránh mất thông báo. */
	private boolean isMuted(Notification notice) {
		// Thông báo sự kiện lưu là GENERAL nhưng bật/tắt theo loại EVENT
		String type = PushMemory.findEventLink(notice.getNotificationId())
				== null ? notice.getNoticeType() : IConstants.NOTICE_EVENT;

		try {
			return PushMuteStore.find(notice.getUserId())
					.contains(type);
		} catch (IOException e) {
			LOG.log(Level.WARNING, "Khong doc duoc cai dat thong bao", e);
			return false;
		}
	}

	private String createPayload(Notification notice, String roleName,
			boolean urgent) {
		String link =
				PushMemory.findEventLink(notice.getNotificationId());

		if (link == null) {
			link = findLink(notice.getNoticeType(), roleName);
		}

		return Json.createObjectBuilder()
				.add("title", shorten(notice.getTitle(), 100))
				.add("body", shorten(notice.getContent(), 300))
				.add("url", link)
				.add("tag", "notice-" + notice.getNotificationId())
				.add("urgent", urgent)
				.build()
				.toString();
	}

	/** Màn hình mở khi người nhận nhấn vào thông báo. */
	private String findLink(String noticeType, String roleName) {
		boolean customer = IConstants.ROLE_CUSTOMER.equals(roleName);
		String home = findHome(roleName);

		if (noticeType == null) {
			return home;
		}
		switch (noticeType) {
		case IConstants.NOTICE_CHAT:
			return home + "?openChat=1";
		case IConstants.NOTICE_SOS:
			return customer ? "/HT_GuiSOS.xhtml" : "/HT_XuLySOS.xhtml";
		case IConstants.NOTICE_DELAY:
		case IConstants.NOTICE_SCHEDULE_CHANGE:
		case IConstants.NOTICE_WEATHER:
		case IConstants.NOTICE_EMERGENCY:
			return customer ? "/TR_TheoDoiTour.xhtml" : home;
		case IConstants.NOTICE_BOOKING_INFO:
		case IConstants.NOTICE_CANCEL:
		case IConstants.NOTICE_REVIEW_REMINDER:
			return customer ? "/BK_LichSu.xhtml" : home;
		default:
			return home;
		}
	}

	private String findHome(String roleName) {
		if (IConstants.ROLE_ADMIN.equals(roleName)) {
			return "/HM_Admin.xhtml";
		}
		if (IConstants.ROLE_OPERATOR.equals(roleName)) {
			return "/HM_Operator.xhtml";
		}
		if (IConstants.ROLE_GUIDE.equals(roleName)) {
			return "/HM_Guide.xhtml";
		}
		if (IConstants.ROLE_ACCOUNTANT.equals(roleName)) {
			return "/HM_Accountant.xhtml";
		}
		return "/HM_Customer.xhtml";
	}

	private String shorten(String value, int length) {
		if (value == null) {
			return "";
		}
		return value.length() <= length ? value
				: value.substring(0, length - 3) + "...";
	}
}
