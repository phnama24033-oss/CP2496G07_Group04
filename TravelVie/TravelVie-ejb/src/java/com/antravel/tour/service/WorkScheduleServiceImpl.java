//--------------------------- MAIN ---------------------------//
//  Filename	:	WorkScheduleServiceImpl.java
//  Purpose		:	Cài đặt WorkScheduleService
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
import com.antravel.entity.UserAccount;
import com.antravel.event.service.AssignedEventTaskView;
import com.antravel.event.service.EventTaskService;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Cài đặt WorkScheduleService. Công việc sự kiện lấy qua EventTaskService,
 * không đọc trực tiếp bảng của module sự kiện.
 * @author Project Team
 */
@Stateless
public class WorkScheduleServiceImpl extends AbstractService
		implements WorkScheduleService {

	private static final List<String> STAFF_ROLES = List.of(
			IConstants.ROLE_OPERATOR, IConstants.ROLE_GUIDE,
			IConstants.ROLE_ACCOUNTANT, IConstants.ROLE_ADMIN);

	@EJB
	private EventTaskService eventTaskService;

	// Methods ---------------------------------------------------

	@Override
	public List<WorkItem> findWork(Integer userId, LocalDateTime from,
			LocalDateTime to) {
		requireStaff(userId);
		check(from != null && to != null && to.isAfter(from),
				"Khoảng thời gian xem lịch không hợp lệ.");
		List<WorkItem> items = new ArrayList<WorkItem>();
		for (Object[] row : em.createQuery("SELECT d, t.tourName "
				+ "FROM TripAssignment a, Departure d, Tour t "
				+ "WHERE a.departureId = d.departureId "
				+ "AND d.tourId = t.tourId AND a.userId = :userId "
				+ "AND d.status <> :cancelled "
				+ "AND d.startAt < :toTime AND d.endAt > :fromTime",
				Object[].class)
				.setParameter("userId", userId)
				.setParameter("cancelled", IConstants.DEPARTURE_CANCELLED)
				.setParameter("fromTime", from)
				.setParameter("toTime", to)
				.getResultList()) {
			items.add(WorkItem.of((Departure) row[0], (String) row[1]));
		}
		for (AssignedEventTaskView view
				: eventTaskService.findMyTasks(userId)) {
			WorkItem item = WorkItem.of(view);
			if (item.overlaps(from, to)) {
				items.add(item);
			}
		}
		items.sort(Comparator.comparing(WorkItem::getStartAt)
				.thenComparing(WorkItem::getEndAt)
				.thenComparing(WorkItem::getKind)
				.thenComparing(WorkItem::getRecordId));
		return items;
	}

	@Override
	public WorkItem findNextWork(Integer userId, LocalDateTime after) {
		check(after != null, "Khoảng thời gian xem lịch không hợp lệ.");
		// Chuyến chỉ mở trước tối đa từng này ngày nên không cần tìm xa hơn
		return findWork(userId, after, after.plusDays(
				TourRules.MAX_DEPARTURE_ADVANCE_DAYS)).stream()
				.filter(item -> !item.getStartAt().isBefore(after))
				.findFirst().orElse(null);
	}

	/**
	 * Xác thực nhân viên đang hoạt động.
	 * @param userId Mã người xem
	 */
	private void requireStaff(Integer userId) {
		UserAccount user = userId == null ? null
				: em.find(UserAccount.class, userId);
		check(user != null
				&& IConstants.USER_ACTIVE.equals(user.getStatus())
				&& STAFF_ROLES.contains(user.getRoleName()),
				TourRules.ERROR_FORBIDDEN);
	}
}
