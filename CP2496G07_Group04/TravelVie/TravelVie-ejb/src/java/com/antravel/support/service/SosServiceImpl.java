//--------------------------- MAIN ---------------------------//
//  Filename	:	SosServiceImpl.java
//  Purpose		:	Cai dat SosService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:	16/12/2026
//  Content		:	Cài đặt SOS
//  ChangedSign	:
package com.antravel.support.service;

import com.antravel.account.service.AccountService;
import com.antravel.booking.service.BookingService;
import com.antravel.common.AbstractService;
import com.antravel.common.IConstants;
import com.antravel.entity.Departure;
import com.antravel.entity.SosAlert;
import com.antravel.entity.SupportMessage;
import com.antravel.entity.SupportRequest;
import com.antravel.entity.TripAssignment;
import com.antravel.entity.UserAccount;
import com.antravel.tour.service.DepartureService;
import com.antravel.tour.service.RosterService;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Cài đặt SosService. Người phụ trách module support viết code trong file này.
 * @author Project Team
 */
@Stateless
public class SosServiceImpl extends AbstractService
		implements SosService {

	// Private variables ---------------------------------------------

	@EJB
	private AccountService accountService;

	@EJB
	private BookingService bookingService;

	@EJB
	private DepartureService departureService;

	@EJB
	private RosterService rosterService;

	@EJB
	private NoticeService noticeService;

	// Methods ---------------------------------------------------

	@Override
	public SosAlert sendAlert(Integer customerId, Integer departureId,
			String message, BigDecimal latitude, BigDecimal longitude) {
		String text = message == null ? "" : message.trim();
		boolean located = latitude != null && longitude != null;
		check(!text.isEmpty() || located, "Hãy nhập nội dung hoặc chia sẻ vị trí");
		check(text.length() <= 500, "Nội dung tối đa 500 ký tự");
		check((latitude == null) == (longitude == null), "Vị trí không đầy đủ");
		check(!located || (latitude.abs().compareTo(new BigDecimal(90)) <= 0
				&& longitude.abs().compareTo(new BigDecimal(180)) <= 0),
				"Vị trí không hợp lệ");
		check(departureId != null, "Hãy chọn chuyến đi");
		Departure departure = departureService.findDeparture(departureId);
		check(IConstants.DEPARTURE_RUNNING.equals(departure.getStatus()),
				"Chuyến đi chưa khởi hành hoặc đã kết thúc");
		check(bookingService.hasConfirmedBooking(customerId, departureId),
				"Bạn không có trong chuyến đi này");
		LocalDateTime since = LocalDateTime.now()
				.minusMinutes(IConstants.SOS_LIMIT_MINUTES);
		check(em.createQuery("SELECT COUNT(a) FROM SosAlert a"
				+ " WHERE a.customerId = :id AND a.createdAt > :since", Long.class)
				.setParameter("id", customerId)
				.setParameter("since", since)
				.getSingleResult() == 0, "Bạn vừa gửi SOS, vui lòng đợi "
				+ IConstants.SOS_LIMIT_MINUTES + " phút rồi gửi lại");
		// Phòng chat SOS dùng chung bảng với chat thường
		SupportRequest room = new SupportRequest();
		room.setCustomerId(customerId);
		room.setRequestType(IConstants.REQUEST_TYPE_SOS);
		em.persist(room);
		em.flush();
		SosAlert alert = new SosAlert();
		alert.setDepartureId(departureId);
		alert.setCustomerId(customerId);
		alert.setRequestId(room.getRequestId());
		alert.setMessage(text.isEmpty() ? null : text);
		if (located) {
			alert.setLatitude(latitude.setScale(6, RoundingMode.HALF_UP));
			alert.setLongitude(longitude.setScale(6, RoundingMode.HALF_UP));
		}
		em.persist(alert);
		em.flush();
		if (!text.isEmpty()) {
			addMessage(room, IConstants.MESSAGE_TEXT, text);
		}
		if (located) {
			addMessage(room, IConstants.MESSAGE_LOCATION,
					alert.getLatitude().toPlainString() + ","
					+ alert.getLongitude().toPlainString());
		}
		String who = accountService.findUser(customerId).getFullName();
		for (Integer id : findHandlerIds(departureId)) {
			noticeService.notifyUser(id, IConstants.NOTICE_SOS, "Cảnh báo SOS",
					who + " cần hỗ trợ khẩn cấp"
					+ (text.isEmpty() ? "" : ": " + text));
		}
		return alert;
	}

	@Override
	public List<SosAlert> findOpenAlerts(Integer staffId) {
		String role = accountService.findUser(staffId).getRoleName();
		boolean guide = IConstants.ROLE_GUIDE.equals(role);
		check(guide || isOperatorOrAdmin(role), "Bạn không có quyền xem SOS");
		List<SosAlert> list = em.createQuery("SELECT a FROM SosAlert a"
				+ " WHERE a.status <> :done ORDER BY a.createdAt", SosAlert.class)
				.setParameter("done", IConstants.SOS_RESOLVED)
				.getResultList();
		if (!guide) {
			return list;
		}
		List<SosAlert> mine = new ArrayList<SosAlert>();
		for (SosAlert a : list) {
			if (isTripGuide(staffId, a.getDepartureId())) {
				mine.add(a);
			}
		}
		return mine;
	}

	@Override
	public List<SosAlert> findAlertsOfCustomer(Integer customerId) {
		return em.createQuery("SELECT a FROM SosAlert a"
				+ " WHERE a.customerId = :id ORDER BY a.createdAt DESC",
				SosAlert.class)
				.setParameter("id", customerId)
				.getResultList();
	}

	@Override
	public void acceptAlert(Integer staffId, Integer sosId) {
		SosAlert alert = require(SosAlert.class, sosId, "Không tìm thấy cảnh báo");
		UserAccount staff = accountService.findUser(staffId);
		check(isOperatorOrAdmin(staff.getRoleName())
				|| (IConstants.ROLE_GUIDE.equals(staff.getRoleName())
				&& isTripGuide(staffId, alert.getDepartureId())),
				"Bạn không có quyền tiếp nhận cảnh báo này");
		// Cập nhật có điều kiện để hai người không cùng tiếp nhận
		int count = em.createQuery("UPDATE SosAlert a SET a.status = :accepted,"
				+ " a.handlerId = :staff, a.acceptedAt = :now"
				+ " WHERE a.sosId = :id AND a.status = :fresh")
				.setParameter("accepted", IConstants.SOS_ACCEPTED)
				.setParameter("staff", staffId)
				.setParameter("now", LocalDateTime.now())
				.setParameter("id", sosId)
				.setParameter("fresh", IConstants.SOS_NEW)
				.executeUpdate();
		check(count == 1, "Cảnh báo đã có người tiếp nhận hoặc đã xử lý xong");
		SupportRequest room = em.find(SupportRequest.class, alert.getRequestId());
		room.setAssigneeId(staffId);
		room.setStatus(IConstants.REQUEST_IN_PROGRESS);
		noticeService.notifyUser(alert.getCustomerId(), IConstants.NOTICE_SOS,
				"SOS đã được tiếp nhận",
				"Nhân viên " + staff.getFullName() + " đang hỗ trợ bạn");
	}

	@Override
	public void resolveAlert(Integer operatorId, Integer sosId,
			String resultNote) {
		SosAlert alert = require(SosAlert.class, sosId, "Không tìm thấy cảnh báo");
		check(isOperatorOrAdmin(accountService.findUser(operatorId).getRoleName()),
				"Chỉ điều hành viên được đóng cảnh báo");
		String note = resultNote == null ? "" : resultNote.trim();
		check(!note.isEmpty() && note.length() <= 1000,
				"Kết quả xử lý từ 1 đến 1000 ký tự");
		check(!IConstants.SOS_RESOLVED.equals(alert.getStatus()),
				"Cảnh báo đã được xử lý xong");
		LocalDateTime now = LocalDateTime.now();
		alert.setStatus(IConstants.SOS_RESOLVED);
		if (alert.getHandlerId() == null) {
			alert.setHandlerId(operatorId);
			alert.setAcceptedAt(now);
		}
		alert.setResolvedAt(now);
		alert.setResultNote(note);
		em.find(SupportRequest.class, alert.getRequestId())
				.setStatus(IConstants.REQUEST_CLOSED);
		noticeService.notifyUser(alert.getCustomerId(), IConstants.NOTICE_SOS,
				"SOS đã được xử lý", "Kết quả: " + note);
	}

	@Override
	public void sendEmergencyNotice(Integer guideId, Integer departureId,
			String content) {
		String text = content == null ? "" : content.trim();
		check(!text.isEmpty() && text.length() <= 1000,
				"Nội dung từ 1 đến 1000 ký tự");
		check(departureId != null && isTripGuide(guideId, departureId),
				"Bạn không phải hướng dẫn viên của chuyến này");
		check(IConstants.DEPARTURE_RUNNING.equals(
				departureService.findDeparture(departureId).getStatus()),
				"Chuyến đi chưa khởi hành hoặc đã kết thúc");
		noticeService.notifyDeparture(departureId, guideId,
				IConstants.NOTICE_EMERGENCY, "Thông báo khẩn từ hướng dẫn viên",
				text);
	}

	@Override
	public List<SosAlert> findAlerts(LocalDateTime fromTime,
			LocalDateTime toTime) {
		LocalDateTime from = fromTime == null ? LocalDateTime.of(2000, 1, 1, 0, 0)
				: fromTime;
		LocalDateTime to = toTime == null ? LocalDateTime.now().plusDays(1)
				: toTime;
		return em.createQuery("SELECT a FROM SosAlert a WHERE a.createdAt"
				+ " BETWEEN :from AND :to ORDER BY a.createdAt DESC",
				SosAlert.class)
				.setParameter("from", from)
				.setParameter("to", to)
				.getResultList();
	}

	@Override
	public SosAlert findAlertByRequest(Integer requestId) {
		List<SosAlert> list = em.createQuery("SELECT a FROM SosAlert a"
				+ " WHERE a.requestId = :id", SosAlert.class)
				.setParameter("id", requestId)
				.getResultList();
		return list.isEmpty() ? null : list.get(0);
	}

	private void addMessage(SupportRequest room, String type, String content) {
		SupportMessage message = new SupportMessage();
		message.setRequestId(room.getRequestId());
		message.setSenderId(room.getCustomerId());
		message.setMessageType(type);
		message.setContent(content);
		em.persist(message);
	}

	/** Mọi điều hành viên và các hướng dẫn viên của chuyến */
	private Set<Integer> findHandlerIds(Integer departureId) {
		Set<Integer> ids = new HashSet<Integer>();
		for (UserAccount u : accountService.findUsers(IConstants.ROLE_OPERATOR)) {
			ids.add(u.getUserId());
		}
		for (TripAssignment a : rosterService.findAssignments(departureId)) {
			if (IConstants.DUTY_GUIDE.equals(a.getDuty())) {
				ids.add(a.getUserId());
			}
		}
		return ids;
	}

	private boolean isTripGuide(Integer userId, Integer departureId) {
		for (TripAssignment a : rosterService.findAssignments(departureId)) {
			if (userId.equals(a.getUserId())
					&& IConstants.DUTY_GUIDE.equals(a.getDuty())) {
				return true;
			}
		}
		return false;
	}

	private boolean isOperatorOrAdmin(String role) {
		return IConstants.ROLE_OPERATOR.equals(role)
				|| IConstants.ROLE_ADMIN.equals(role);
	}
}
