//--------------------------- MAIN ---------------------------//
//  Filename	:	TripMessageServiceImpl.java
//  Purpose		:	Cài đặt TripMessageService
//  Create date	:	28/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.service;

import com.antravel.common.AbstractService;
import com.antravel.common.IConstants;
import com.antravel.entity.Departure;
import com.antravel.entity.Notification;
import com.antravel.entity.Tour;
import com.antravel.entity.UserAccount;
import com.antravel.support.service.NoticeService;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Cài đặt TripMessageService. Tin nhắn lưu trong bảng thông báo có sẵn.
 * @author Project Team
 */
@Stateless
public class TripMessageServiceImpl extends AbstractService
		implements TripMessageService {

	private static final int THREAD_LIMIT = 100;
	private static final int MAX_CONTENT_LENGTH = 1000;

	@EJB
	private NoticeService noticeService;

	@EJB
	private TripEventPublisher tripEventPublisher;

	// Methods ---------------------------------------------------

	@Override
	public List<TripMessage> openThread(Integer departureId, Integer guideId,
			Integer actorId) {
		UserAccount actor = requireMember(departureId, guideId, actorId);
		boolean byGuide = isGuide(actor);
		noticeService.readTripMessages(departureId, guideId, byGuide);
		List<TripMessage> result = new ArrayList<TripMessage>();
		for (Notification message : noticeService.findTripMessages(
				departureId, guideId, THREAD_LIMIT)) {
			UserAccount sender = em.find(UserAccount.class,
					message.getSenderId());
			result.add(new TripMessage(
					sender == null ? "" : sender.getFullName(),
					message.getContent(), message.getCreatedAt(),
					guideId.equals(message.getSenderId()) == byGuide));
		}
		return result;
	}

	@Override
	public void send(Integer departureId, Integer guideId, Integer actorId,
			String content) {
		UserAccount actor = requireMember(departureId, guideId, actorId);
		Departure departure = em.find(Departure.class, departureId);
		check(IConstants.DEPARTURE_RUNNING.equals(departure.getStatus()),
				"Chỉ nhắn tin được khi chuyến đang chạy.");
		String text = content == null ? "" : content.trim();
		check(!text.isEmpty(), "Vui lòng nhập nội dung tin nhắn.");
		check(text.length() <= MAX_CONTENT_LENGTH,
				"Tin nhắn không quá 1.000 ký tự.");

		Set<Integer> audience = new HashSet<Integer>();
		Integer receiverId = guideId;
		if (isGuide(actor)) {
			List<UserAccount> managers = findManagers(departure, guideId);
			check(!managers.isEmpty(),
					"Chuyến này chưa có người quản lý để nhận tin nhắn.");
			receiverId = managers.get(0).getUserId();
			managers.forEach(manager -> audience.add(manager.getUserId()));
		} else {
			audience.add(guideId);
		}
		noticeService.sendTripMessage(departureId, actorId, receiverId,
				"Tin nhắn chuyến số " + departureId + " từ "
				+ actor.getFullName(), text, isGuide(actor)
				? "/TR_ChuyenDangChay.xhtml"
				: "/TR_ThucHienTour.xhtml?departureId=" + departureId);
		tripEventPublisher.publishAfterCommit(TripEvent.internalNotice(
				departureId, "Tin nhắn từ " + actor.getFullName(), text,
				audience));
	}

	/**
	 * Người quản lý nhận tin của hướng dẫn viên: những người đã nhắn, gần
	 * nhất đứng đầu, sau cùng là người tạo tour.
	 * @param departure Chuyến
	 * @param guideId Mã hướng dẫn viên
	 * @return Danh sách không trùng, chỉ gồm người còn quyền quản lý chuyến
	 */
	private List<UserAccount> findManagers(Departure departure,
			Integer guideId) {
		List<Integer> ids = new ArrayList<Integer>();
		for (Notification message : noticeService.findTripMessages(
				departure.getDepartureId(), guideId, THREAD_LIMIT)) {
			ids.add(0, message.getSenderId());
		}
		Tour tour = em.find(Tour.class, departure.getTourId());
		if (tour != null) {
			ids.add(tour.getCreatorId());
		}
		return ids.stream().distinct().filter(Objects::nonNull)
				.map(id -> em.find(UserAccount.class, id))
				.filter(user -> isManager(user, tour)).toList();
	}

	/**
	 * Xác thực người xem là quản lý của chuyến hoặc chính hướng dẫn viên đó.
	 * @param departureId Mã chuyến
	 * @param guideId Mã hướng dẫn viên của cuộc trò chuyện
	 * @param actorId Mã người xem
	 * @return Tài khoản người xem
	 */
	private UserAccount requireMember(Integer departureId, Integer guideId,
			Integer actorId) {
		check(departureId != null && guideId != null && actorId != null,
				"Vui lòng chọn chuyến và hướng dẫn viên cần nhắn tin.");
		Departure departure = require(Departure.class, departureId,
				"Không tìm thấy chuyến.");
		UserAccount actor = em.find(UserAccount.class, actorId);
		check(isGuide(actor) ? guideId.equals(actorId)
				&& IConstants.USER_ACTIVE.equals(actor.getStatus())
				: isManager(actor, em.find(Tour.class,
						departure.getTourId())), TourRules.ERROR_FORBIDDEN);
		check(em.createQuery("SELECT COUNT(a) FROM TripAssignment a "
				+ "WHERE a.departureId = :departureId "
				+ "AND a.userId = :guideId AND a.duty = :duty", Long.class)
				.setParameter("departureId", departureId)
				.setParameter("guideId", guideId)
				.setParameter("duty", IConstants.DUTY_GUIDE)
				.getSingleResult() > 0,
				"Hướng dẫn viên này không còn phụ trách chuyến.");
		return actor;
	}

	private static boolean isGuide(UserAccount user) {
		return user != null
				&& IConstants.ROLE_GUIDE.equals(user.getRoleName());
	}

	private static boolean isManager(UserAccount user, Tour tour) {
		return user != null
				&& IConstants.USER_ACTIVE.equals(user.getStatus())
				&& (IConstants.ROLE_ADMIN.equals(user.getRoleName())
				|| IConstants.ROLE_OPERATOR.equals(user.getRoleName())
				&& tour != null
				&& user.getUserId().equals(tour.getCreatorId()));
	}
}
