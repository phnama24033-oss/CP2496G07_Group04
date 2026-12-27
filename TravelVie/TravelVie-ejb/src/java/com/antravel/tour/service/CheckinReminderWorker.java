//--------------------------- MAIN ---------------------------//
//  Filename	:	CheckinReminderWorker.java
//  Purpose		:	Nhắc check-in cho một chuyến trong giao dịch riêng
//  Create date	:	27/12/2026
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
import com.antravel.entity.DmPlace;
import com.antravel.entity.StopCheckin;
import com.antravel.entity.Tour;
import com.antravel.entity.TourStop;
import com.antravel.support.service.NoticeService;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Lưu lời nhắc quá giờ check-in của từng chuyến. Không gửi cho khách.
 * @author Project Team
 */
@Stateless
public class CheckinReminderWorker extends AbstractService {

	private static final DateTimeFormatter TIME_FORMAT =
			DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

	@EJB
	private NoticeService noticeService;

	// Methods ---------------------------------------------------

	/**
	 * @return Mã các chuyến đang chạy
	 */
	public List<Integer> findRunningIds() {
		return em.createQuery("SELECT d.departureId FROM Departure d "
				+ "WHERE d.status = :running ORDER BY d.departureId",
				Integer.class)
				.setParameter("running", IConstants.DEPARTURE_RUNNING)
				.getResultList();
	}

	/**
	 * Kiểm tra điểm kế tiếp của một chuyến và lưu lời nhắc còn thiếu. Khóa
	 * chuyến giống FieldService.checkIn nên không nhắc điểm vừa check-in.
	 * @param departureId Mã chuyến
	 * @return Sự kiện cần phát sau khi giao dịch này đã lưu xong
	 */
	@TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
	public List<TripEvent> remind(Integer departureId) {
		List<TripEvent> events = new ArrayList<TripEvent>();
		Departure departure = em.find(Departure.class, departureId,
				LockModeType.PESSIMISTIC_WRITE);
		if (departure == null || !IConstants.DEPARTURE_RUNNING.equals(
				departure.getStatus())) {
			return events;
		}
		TripStop next = loadItinerary(departure).getNextStop();
		long overdue = next == null ? 0 : next.getOverdueMinutes(
				LocalDateTime.now(TourRules.BUSINESS_ZONE));
		if (overdue <= IConstants.LATE_MINUTES) {
			return events;
		}
		String title = TripStop.reminderTitle(next.getStop());
		String place = next.getPlaceName() + " (dự kiến "
				+ next.getPlannedAt().format(TIME_FORMAT) + ")";
		addReminder(events, departureId, title, "Đoàn đã quá giờ đến " + place
				+ ". Hãy check-in hoặc báo trễ cho khách.",
				findGuideIds(departureId));
		if (overdue > TourRules.REMIND_CREATOR_MINUTES) {
			Tour tour = em.find(Tour.class, departure.getTourId());
			if (tour != null && tour.getCreatorId() != null) {
				addReminder(events, departureId, title, "Chuyến \""
						+ tour.getTourName() + "\" quá giờ hơn "
						+ TourRules.REMIND_CREATOR_MINUTES
						+ " phút mà hướng dẫn viên chưa check-in tại "
						+ place + ".", List.of(tour.getCreatorId()));
			}
		}
		return events;
	}

	/**
	 * Lưu lời nhắc cho những người chưa có và gom vào một sự kiện.
	 */
	private void addReminder(List<TripEvent> events, Integer departureId,
			String title, String content, List<Integer> userIds) {
		Set<Integer> reminded = new HashSet<Integer>();
		for (Integer userId : userIds) {
			if (noticeService.remindOnce(departureId, userId,
					IConstants.NOTICE_DELAY, title, content)) {
				reminded.add(userId);
			}
		}
		if (!reminded.isEmpty()) {
			events.add(TripEvent.internalNotice(departureId, title, content,
					reminded));
		}
	}

	private List<Integer> findGuideIds(Integer departureId) {
		return em.createQuery("SELECT a.userId FROM TripAssignment a, "
				+ "UserAccount u WHERE u.userId = a.userId "
				+ "AND a.departureId = :departureId AND a.duty = :duty "
				+ "AND u.status = :active", Integer.class)
				.setParameter("departureId", departureId)
				.setParameter("duty", IConstants.DUTY_GUIDE)
				.setParameter("active", IConstants.USER_ACTIVE)
				.getResultList();
	}

	private TripItinerary loadItinerary(Departure departure) {
		List<TourStop> stops = new ArrayList<TourStop>();
		Map<Integer, DmPlace> places = new HashMap<Integer, DmPlace>();
		for (Object[] row : em.createQuery("SELECT s, p FROM TourStop s "
				+ "LEFT JOIN DmPlace p ON p.placeId = s.placeId "
				+ "WHERE s.tourId = :tourId "
				+ "ORDER BY s.dayNumber, s.stopOrder", Object[].class)
				.setParameter("tourId", departure.getTourId())
				.getResultList()) {
			TourStop stop = (TourStop) row[0];
			stops.add(stop);
			places.put(stop.getPlaceId(), (DmPlace) row[1]);
		}
		return new TripItinerary(departure, stops, places,
				em.createQuery("SELECT c FROM StopCheckin c "
						+ "WHERE c.departureId = :departureId",
						StopCheckin.class)
						.setParameter("departureId",
								departure.getDepartureId())
						.getResultList());
	}
}
