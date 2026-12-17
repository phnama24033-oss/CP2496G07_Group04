//--------------------------- MAIN ---------------------------//
//  Filename	:	SupportServiceImpl.java
//  Purpose		:	Cai dat SupportService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:	14/12/2026
//  Content		:	Cài đặt chat
//  ChangedSign	:
package com.antravel.support.service;

import com.antravel.account.service.AccountService;
import com.antravel.common.AbstractService;
import com.antravel.common.IConstants;
import com.antravel.entity.SosAlert;
import com.antravel.entity.SupportMessage;
import com.antravel.entity.SupportRequest;
import com.antravel.entity.TripAssignment;
import com.antravel.tour.service.RosterService;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.TypedQuery;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * Cài đặt SupportService. Người phụ trách module support viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class SupportServiceImpl extends AbstractService
		implements SupportService {

	// Private variables ---------------------------------------------

	@EJB
	private AccountService accountService;

	@EJB
	private NoticeService noticeService;

	@EJB
	private RosterService rosterService;

	@EJB
	private ChatPresenceBean presence;

	// Methods ---------------------------------------------------

	@Override
	public SupportRequest findOpenChat(Integer customerId) {
		// Phòng SOS (loại "SOS" xếp sau chữ "CHAT") được ưu tiên
		List<SupportRequest> list = em.createQuery(
				"SELECT r FROM SupportRequest r WHERE r.customerId = :id"
				+ " AND r.status <> :closed"
				+ " ORDER BY r.requestType DESC, r.requestId DESC",
				SupportRequest.class)
				.setParameter("id", customerId)
				.setParameter("closed", IConstants.REQUEST_CLOSED)
				.setMaxResults(1)
				.getResultList();
		return list.isEmpty() ? null : list.get(0);
	}

	@Override
	public SupportRequest openChat(Integer customerId) {
		SupportRequest current = findOpenChat(customerId);
		if (current != null) {
			return current;
		}
		SupportRequest request = new SupportRequest();
		request.setCustomerId(customerId);
		request.setRequestType(IConstants.REQUEST_TYPE_CHAT);
		em.persist(request);
		em.flush();
		return request;
	}

	@Override
	public SupportMessage sendMessage(Integer requestId, Integer senderId,
			String content) {
		return save(requestId, senderId, IConstants.MESSAGE_TEXT, content);
	}

	@Override
	public SupportMessage sendAttachment(Integer requestId, Integer senderId,
			String messageType, String content) {
		boolean image = IConstants.MESSAGE_IMAGE.equals(messageType);
		check(image || (IConstants.MESSAGE_LOCATION.equals(messageType)
				&& isLocation(content)), "Nội dung gửi không hợp lệ");
		return save(requestId, senderId, messageType, content);
	}

	@Override
	public SupportMessage findMessage(Long messageId, Integer userId) {
		SupportMessage message = require(SupportMessage.class, messageId,
				"Không tìm thấy tin nhắn");
		// Dùng lại kiểm tra quyền của findMessages
		findMessages(message.getRequestId(), userId, 1);
		return message;
	}

	@Override
	public List<SupportMessage> findHistory(Integer requestId, Integer userId,
			int limit) {
		SupportRequest request = findRequest(requestId);
		check(canView(request, userId), "Bạn không có quyền xem cuộc chat này");
		List<SupportMessage> list = new ArrayList<SupportMessage>(
				em.createQuery("SELECT m FROM SupportMessage m"
				+ " WHERE m.requestId IN (SELECT r.requestId FROM SupportRequest r"
				+ " WHERE r.customerId = :customer)"
				+ " ORDER BY m.messageId DESC", SupportMessage.class)
				.setParameter("customer", request.getCustomerId())
				.setMaxResults(limit)
				.getResultList());
		Collections.reverse(list);
		return list;
	}

	@Override
	public SupportRequest findLastChat(Integer customerId) {
		List<SupportRequest> list = em.createQuery(
				"SELECT r FROM SupportRequest r WHERE r.customerId = :id"
				+ " ORDER BY r.requestId DESC", SupportRequest.class)
				.setParameter("id", customerId)
				.setMaxResults(1)
				.getResultList();
		return list.isEmpty() ? null : list.get(0);
	}

	@Override
	public Integer findLastAssignee(Integer requestId) {
		List<Integer> list = em.createQuery("SELECT r.assigneeId"
				+ " FROM SupportRequest r WHERE r.customerId = :customer"
				+ " AND r.requestType = :type AND r.requestId <> :id"
				+ " AND r.assigneeId IS NOT NULL ORDER BY r.requestId DESC",
				Integer.class)
				.setParameter("customer", findRequest(requestId).getCustomerId())
				.setParameter("type", IConstants.REQUEST_TYPE_CHAT)
				.setParameter("id", requestId)
				.setMaxResults(1)
				.getResultList();
		return list.isEmpty() ? null : list.get(0);
	}

	@Override
	public List<SupportRequest> findClosedRequests(Integer staffId) {
		if (isGuide(staffId)) {
			return findGuideRooms(staffId, true);
		}
		boolean admin = isAdmin(staffId);
		check(admin || isOperator(staffId), "Bạn không có quyền");
		return em.createQuery("SELECT r FROM SupportRequest r"
				+ " WHERE r.status = :closed"
				+ (admin ? "" : " AND r.assigneeId = " + staffId.intValue())
				+ " ORDER BY r.requestId DESC", SupportRequest.class)
				.setParameter("closed", IConstants.REQUEST_CLOSED)
				.setMaxResults(50)
				.getResultList();
	}

	/** Khách xem của mình; điều hành xem khách mình đã hoặc đang hỗ trợ */
	private boolean canView(SupportRequest request, Integer userId) {
		if (userId.equals(request.getCustomerId()) || isAdmin(userId)) {
			return true;
		}
		if (isGuide(userId)) {
			return isGuideOf(request, userId);
		}
		return isOperator(userId) && em.createQuery("SELECT COUNT(r)"
				+ " FROM SupportRequest r WHERE r.customerId = :customer"
				+ " AND (r.assigneeId = :user OR (r.assigneeId IS NULL"
				+ " AND r.status <> :closed))", Long.class)
				.setParameter("customer", request.getCustomerId())
				.setParameter("user", userId)
				.setParameter("closed", IConstants.REQUEST_CLOSED)
				.getSingleResult() > 0;
	}

	private boolean isGuide(Integer userId) {
		return IConstants.ROLE_GUIDE.equals(
				accountService.findUser(userId).getRoleName());
	}

	/** Hướng dẫn viên chỉ thấy phòng SOS của chuyến mình dẫn */
	private boolean isGuideOf(SupportRequest request, Integer userId) {
		if (!IConstants.REQUEST_TYPE_SOS.equals(request.getRequestType())) {
			return false;
		}
		List<SosAlert> alerts = em.createQuery("SELECT a FROM SosAlert a"
				+ " WHERE a.requestId = :id", SosAlert.class)
				.setParameter("id", request.getRequestId())
				.getResultList();
		if (alerts.isEmpty()) {
			return false;
		}
		for (TripAssignment a : rosterService.findAssignments(
				alerts.get(0).getDepartureId())) {
			if (userId.equals(a.getUserId())
					&& IConstants.DUTY_GUIDE.equals(a.getDuty())) {
				return true;
			}
		}
		return false;
	}

	private List<SupportRequest> findGuideRooms(Integer guideId,
			boolean closed) {
		List<SupportRequest> rooms = new ArrayList<SupportRequest>();
		for (SupportRequest r : em.createQuery("SELECT r FROM SupportRequest r"
				+ " WHERE r.requestType = :sos AND r.status "
				+ (closed ? "=" : "<>") + " :closed"
				+ " AND (r.assigneeId IS NULL OR r.assigneeId = :id)"
				+ " ORDER BY r.requestId DESC", SupportRequest.class)
				.setParameter("sos", IConstants.REQUEST_TYPE_SOS)
				.setParameter("closed", IConstants.REQUEST_CLOSED)
				.setParameter("id", guideId)
				.setMaxResults(50)
				.getResultList()) {
			if (isGuideOf(r, guideId)) {
				rooms.add(r);
			}
		}
		return rooms;
	}

	private boolean isLocation(String value) {
		if (value == null || !value.matches(
				"-?\\d{1,3}(\\.\\d{1,8})?,-?\\d{1,3}(\\.\\d{1,8})?")) {
			return false;
		}
		String[] part = value.split(",");
		return Math.abs(Double.parseDouble(part[0])) <= 90
				&& Math.abs(Double.parseDouble(part[1])) <= 180;
	}

	private SupportMessage save(Integer requestId, Integer senderId,
			String messageType, String content) {
		SupportRequest request = findRequest(requestId);
		String text = content == null ? "" : content.trim();
		boolean fromCustomer = senderId.equals(request.getCustomerId());
		check(fromCustomer || senderId.equals(request.getAssigneeId()),
				"Bạn cần nhận cuộc chat trước khi trả lời");
		check(!IConstants.REQUEST_CLOSED.equals(request.getStatus()),
				"Cuộc chat đã đóng");
		check(!text.isEmpty() && text.length() <= 2000,
				"Tin nhắn từ 1 đến 2000 ký tự");
		SupportMessage message = new SupportMessage();
		message.setRequestId(requestId);
		message.setSenderId(senderId);
		message.setContent(text);
		message.setMessageType(messageType);
		em.persist(message);
		em.flush();
		Integer receiverId = fromCustomer
				? request.getAssigneeId() : request.getCustomerId();
		if (receiverId != null && !presence.isOnline(receiverId)) {
			noticeService.notifyUser(receiverId, IConstants.NOTICE_CHAT,
					"Tin nhắn hỗ trợ mới", preview(messageType, text));
		}
		return message;
	}

	@Override
	public List<SupportMessage> findMessages(Integer requestId, Integer userId,
			int limit) {
		SupportRequest request = findRequest(requestId);
		check(canView(request, userId), "Bạn không có quyền xem cuộc chat này");
		List<SupportMessage> list = new ArrayList<SupportMessage>(
				em.createQuery("SELECT m FROM SupportMessage m"
				+ " WHERE m.requestId = :id ORDER BY m.messageId DESC",
				SupportMessage.class)
				.setParameter("id", requestId)
				.setMaxResults(limit)
				.getResultList());
		Collections.reverse(list);
		return list;
	}

	@Override
	public List<SupportRequest> findRequests(Integer staffId) {
		if (isGuide(staffId)) {
			return findGuideRooms(staffId, false);
		}
		boolean admin = isAdmin(staffId);
		check(admin || isOperator(staffId), "Bạn không có quyền");
		return em.createQuery("SELECT r FROM SupportRequest r"
				+ " WHERE r.status <> :closed"
				+ (admin ? "" : " AND (r.assigneeId IS NULL"
				+ " OR r.assigneeId = " + staffId.intValue() + ")")
				+ " ORDER BY r.requestId", SupportRequest.class)
				.setParameter("closed", IConstants.REQUEST_CLOSED)
				.getResultList();
	}

	@Override
	public void takeRequest(Integer requestId, Integer staffId) {
		boolean admin = isAdmin(staffId);
		check(admin || isOperator(staffId), "Bạn không có quyền");
		check(IConstants.REQUEST_TYPE_CHAT.equals(
				findRequest(requestId).getRequestType()),
				"Hãy tiếp nhận SOS ở chức năng SOS");
		// Cập nhật có điều kiện để hai người không cùng nhận một cuộc chat;
		// ADMIN được nhận lại cuộc chat đang thuộc người khác
		int count = em.createQuery("UPDATE SupportRequest r"
				+ " SET r.assigneeId = :staff, r.status = :status"
				+ " WHERE r.requestId = :id AND r.status <> :closed"
				+ (admin ? "" : " AND (r.assigneeId IS NULL"
				+ " OR r.assigneeId = :staff)"))
				.setParameter("staff", staffId)
				.setParameter("status", IConstants.REQUEST_IN_PROGRESS)
				.setParameter("id", requestId)
				.setParameter("closed", IConstants.REQUEST_CLOSED)
				.executeUpdate();
		check(count == 1, "Cuộc chat đã có người nhận hoặc đã đóng");
		em.refresh(findRequest(requestId));
	}

	@Override
	public void closeRequest(Integer requestId, Integer staffId) {
		SupportRequest request = findRequest(requestId);
		check(staffId.equals(request.getAssigneeId()) || isAdmin(staffId),
				"Bạn không phụ trách cuộc chat này");
		request.setStatus(IConstants.REQUEST_CLOSED);
	}

	@Override
	public List<SupportRequest> closeIdle(int idleMinutes) {
		LocalDateTime cutoff = LocalDateTime.now().minusMinutes(idleMinutes);
		List<SupportRequest> done = new ArrayList<SupportRequest>();
		for (SupportRequest r : findOpenChats(null)) {
			SupportMessage last = findLastMessage(r.getRequestId());
			LocalDateTime time = last == null ? r.getCreatedAt() : last.getSentAt();
			if (time.isBefore(cutoff)) {
				r.setStatus(IConstants.REQUEST_CLOSED);
				done.add(r);
			}
		}
		return done;
	}

	@Override
	public List<SupportRequest> releaseUnanswered(Collection<Integer> onlineIds,
			int waitMinutes) {
		LocalDateTime cutoff = LocalDateTime.now().minusMinutes(waitMinutes);
		List<SupportRequest> done = new ArrayList<SupportRequest>();
		for (SupportRequest r : findOpenChats(IConstants.REQUEST_IN_PROGRESS)) {
			SupportMessage last = findLastMessage(r.getRequestId());
			if (!onlineIds.contains(r.getAssigneeId()) && last != null
					&& last.getSenderId().equals(r.getCustomerId())
					&& last.getSentAt().isBefore(cutoff)) {
				r.setAssigneeId(null);
				r.setStatus(IConstants.REQUEST_OPEN);
				done.add(r);
			}
		}
		return done;
	}

	private List<SupportRequest> findOpenChats(String status) {
		TypedQuery<SupportRequest> query = em.createQuery(
				"SELECT r FROM SupportRequest r WHERE r.requestType = :type"
				+ " AND r.status <> :closed"
				+ (status == null ? "" : " AND r.status = :status"),
				SupportRequest.class)
				.setParameter("type", IConstants.REQUEST_TYPE_CHAT)
				.setParameter("closed", IConstants.REQUEST_CLOSED);
		if (status != null) {
			query.setParameter("status", status);
		}
		return query.getResultList();
	}

	private SupportMessage findLastMessage(Integer requestId) {
		List<SupportMessage> list = em.createQuery("SELECT m FROM SupportMessage m"
				+ " WHERE m.requestId = :id ORDER BY m.messageId DESC",
				SupportMessage.class)
				.setParameter("id", requestId)
				.setMaxResults(1)
				.getResultList();
		return list.isEmpty() ? null : list.get(0);
	}

	private String preview(String messageType, String text) {
		if (IConstants.MESSAGE_IMAGE.equals(messageType)) {
			return "Đã gửi một ảnh";
		}
		if (IConstants.MESSAGE_LOCATION.equals(messageType)) {
			return "Đã chia sẻ vị trí";
		}
		return text.length() > 1000 ? text.substring(0, 1000) : text;
	}

	private SupportRequest findRequest(Integer requestId) {
		return require(SupportRequest.class, requestId,
				"Không tìm thấy cuộc chat");
	}

	private boolean isAdmin(Integer userId) {
		return IConstants.ROLE_ADMIN.equals(
				accountService.findUser(userId).getRoleName());
	}

	private boolean isOperator(Integer userId) {
		return IConstants.ROLE_OPERATOR.equals(
				accountService.findUser(userId).getRoleName());
	}
}
