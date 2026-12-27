//--------------------------- MAIN ---------------------------//
//  Filename	:	RosterServiceImpl.java
//  Purpose		:	Cai dat RosterService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:	16/12/2026
//  Content		:	Cài findAssignments, findSchedule cho SOS
//  ChangedSign	:
package com.antravel.tour.service;

import com.antravel.account.service.AuditService;
import com.antravel.common.AbstractService;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.entity.Departure;
import com.antravel.entity.Tour;
import com.antravel.entity.TripAssignment;
import com.antravel.entity.UserAccount;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Cài đặt RosterService. Người phụ trách module tour viết code trong file này.
 * @author Project Team
 */
@Stateless
public class RosterServiceImpl extends AbstractService
		implements RosterService {

	@EJB
	private AuditService auditService;

	private static final DateTimeFormatter DATE_TIME_FORMAT =
			DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

	// Methods ---------------------------------------------------

	@Override
	public List<String> assignStaff(Integer departureId, Integer userId,
			String duty) {
		throw new BusinessException(
				"Không thể phân công khi chưa xác thực người tạo tour.");
	}

	@Override
	public List<String> assignStaff(Integer departureId, Integer userId,
			String duty, Integer creatorId) {
		UserAccount creator = requireTourCreator(creatorId);
		Departure departure = requireManagedDeparture(departureId, creator);
		check(IConstants.DEPARTURE_SCHEDULED.equals(departure.getStatus()),
				"Chỉ có thể phân công nhân sự cho chuyến đang lên lịch.");
		check(departure.getStartAt() != null
				&& departure.getEndAt() != null
				&& departure.getEndAt().isAfter(departure.getStartAt()),
				"Thời gian chuyến không hợp lệ để kiểm tra lịch nhân sự.");
		check(departure.getEndAt().isAfter(
				LocalDateTime.now(TourRules.BUSINESS_ZONE)),
				"Chuyến đã quá thời gian kết thúc nên không thể phân công.");
		check(IConstants.DUTY_GUIDE.equals(duty)
				|| IConstants.DUTY_STAFF.equals(duty),
				"Nhiệm vụ phân công không hợp lệ.");

		UserAccount staff = requireAssignableUser(userId, duty);
		// Khóa nhân sự để hai người không cùng xếp trùng lịch một lúc
		em.find(UserAccount.class, staff.getUserId(),
				LockModeType.PESSIMISTIC_WRITE);
		TripAssignment existing = findAssignment(departureId, userId);
		check(existing == null, "Nhân sự đã được phân công cho chuyến này.");

		List<String> warnings = new ArrayList<String>();
		List<ScheduleConflict> conflicts = findConflicts(staff.getUserId(),
				departure);
		check(conflicts.isEmpty() || !IConstants.DUTY_GUIDE.equals(duty),
				"Hướng dẫn viên " + staff.getFullName()
				+ " đã dẫn chuyến khác trùng thời gian: "
				+ describe(conflicts) + ". Vui lòng chọn người khác.");
		if (!conflicts.isEmpty()) {
			warnings.add("Cảnh báo: nhân sự bị trùng lịch với "
					+ describe(conflicts) + ".");
		}

		TripAssignment assignment = new TripAssignment();
		assignment.setDepartureId(departureId);
		assignment.setUserId(userId);
		assignment.setDuty(duty);
		assignment.setCommission(BigDecimal.ZERO);
		em.persist(assignment);
		em.flush();
		auditService.writeLog(creatorId, "TOUR", IConstants.ACTION_INSERT,
				departureId + ":" + userId, null,
				assignmentJson(assignment));
		return warnings;
	}

	@Override
	public List<ScheduleConflict> findScheduleConflicts(Integer departureId,
			Integer userId, Integer creatorId) {
		UserAccount creator = requireTourCreator(creatorId);
		Departure departure = requireManagedDeparture(departureId, creator);
		check(userId != null, "Vui lòng chọn nhân sự.");
		check(departure.getStartAt() != null && departure.getEndAt() != null,
				"Thời gian chuyến không hợp lệ để kiểm tra lịch nhân sự.");
		return findConflicts(userId, departure);
	}

	@Override
	public void removeStaff(Integer departureId, Integer userId) {
		throw new BusinessException(
				"Không thể bỏ phân công khi chưa xác thực người tạo tour.");
	}

	@Override
	public void removeStaff(Integer departureId, Integer userId,
			Integer creatorId) {
		UserAccount creator = requireTourCreator(creatorId);
		Departure departure = requireManagedDeparture(departureId, creator);
		check(IConstants.DEPARTURE_SCHEDULED.equals(departure.getStatus()),
				"Chỉ có thể bỏ phân công khi chuyến đang lên lịch.");
		TripAssignment assignment = findAssignment(departureId, userId);
		check(assignment != null, "Không tìm thấy phân công cần xóa.");
		check(!IConstants.DUTY_GUIDE.equals(assignment.getDuty())
				|| departure.getStartAt().isAfter(
						LocalDateTime.now(TourRules.BUSINESS_ZONE)
						.plusHours(TourRules.GUIDE_LOCK_HOURS))
				|| countGuides(departureId) > 1,
				"Chuyến sắp khởi hành trong " + TourRules.GUIDE_LOCK_HOURS
				+ " giờ tới và chỉ còn một hướng dẫn viên. Hãy phân công "
				+ "người thay thế trước khi bỏ người này.");
		String oldJson = assignmentJson(assignment);
		em.remove(assignment);
		em.flush();
		auditService.writeLog(creatorId, "TOUR", IConstants.ACTION_DELETE,
				departureId + ":" + userId, oldJson, null);
	}

	@Override
	public List<TripAssignment> findAssignments(Integer departureId) {
		return em.createQuery("SELECT a FROM TripAssignment a"
				+ " WHERE a.departureId = :id", TripAssignment.class)
				.setParameter("id", departureId)
				.getResultList();
	}

	@Override
	public List<TripAssignment> findAssignments(Integer departureId,
			Integer creatorId) {
		UserAccount creator = requireTourCreator(creatorId);
		requireManagedDeparture(departureId, creator);
		return findAssignments(departureId);
	}

	@Override
	public List<Departure> findSchedule(Integer userId) {
		return em.createQuery("SELECT d FROM Departure d WHERE d.departureId IN"
				+ " (SELECT a.departureId FROM TripAssignment a"
				+ " WHERE a.userId = :user) ORDER BY d.startAt DESC",
				Departure.class)
				.setParameter("user", userId)
				.getResultList();
	}

	@Override
	public List<Departure> findSchedule(Integer userId, Integer actorId) {
		check(userId != null && Objects.equals(userId, actorId),
				"Bạn chỉ có thể xem lịch phân công của chính mình.");
		UserAccount user = require(UserAccount.class, actorId,
				"Không tìm thấy tài khoản.");
		check(IConstants.USER_ACTIVE.equals(user.getStatus())
				&& (IConstants.ROLE_GUIDE.equals(user.getRoleName())
				|| IConstants.ROLE_OPERATOR.equals(user.getRoleName())
				|| IConstants.ROLE_TOUR_CREATOR.equals(user.getRoleName())),
				"Tài khoản không có quyền xem lịch phân công.");
		return findSchedule(userId);
	}

	@Override
	public List<TripAssignment> findHistory(Integer guideId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void updateCommission(Integer departureId, Integer userId,
			BigDecimal commission) {
		// Implementation go here
		throw notImplemented();
	}

	/**
	 * Xác thực tài khoản người tạo tour đang hoạt động.
	 * @param creatorId Mã người tạo tour
	 * @return Tài khoản hợp lệ
	 */
	private UserAccount requireTourCreator(Integer creatorId) {
		UserAccount creator = creatorId == null
				? null : em.find(UserAccount.class, creatorId);
		check(creator != null
				&& IConstants.USER_ACTIVE.equals(creator.getStatus())
				&& (IConstants.ROLE_TOUR_CREATOR.equals(
						creator.getRoleName())
				|| IConstants.ROLE_OPERATOR.equals(creator.getRoleName())),
				"Bạn không có quyền thực hiện thao tác này.");
		return creator;
	}

	/**
	 * Kiểm tra chuyến thuộc tour của người tạo và đang tồn tại.
	 * @param departureId Mã chuyến
	 * @param creator Người tạo tour
	 * @return Chuyến hợp lệ
	 */
	private Departure requireManagedDeparture(Integer departureId,
			UserAccount creator) {
		Departure departure = require(Departure.class, departureId,
				"Không tìm thấy chuyến.");
		Tour tour = require(Tour.class, departure.getTourId(),
				"Không tìm thấy tour của chuyến.");
		check(Objects.equals(tour.getCreatorId(), creator.getUserId()),
				"Bạn không có quyền quản lý nhân sự của chuyến này.");
		return departure;
	}

	/**
	 * Kiểm tra nhân sự còn hoạt động và phù hợp với nhiệm vụ.
	 * @param userId Mã nhân sự
	 * @param duty Nhiệm vụ
	 * @return Tài khoản nhân sự
	 */
	private UserAccount requireAssignableUser(Integer userId, String duty) {
		UserAccount staff = userId == null
				? null : em.find(UserAccount.class, userId);
		boolean roleMatches = staff != null
				&& (IConstants.DUTY_GUIDE.equals(duty)
				? IConstants.ROLE_GUIDE.equals(staff.getRoleName())
				: IConstants.ROLE_OPERATOR.equals(staff.getRoleName())
				|| IConstants.ROLE_TOUR_CREATOR.equals(staff.getRoleName()));
		check(staff != null && IConstants.USER_ACTIVE.equals(staff.getStatus())
				&& roleMatches,
				"Nhân sự không tồn tại, đã ngừng hoạt động hoặc sai vai trò.");
		return staff;
	}

	/**
	 * Tìm phân công có cùng chuyến và nhân sự.
	 * @param departureId Mã chuyến
	 * @param userId Mã nhân sự
	 * @return Phân công hoặc null
	 */
	private TripAssignment findAssignment(Integer departureId,
			Integer userId) {
		List<TripAssignment> assignments = em.createQuery(
				"SELECT a FROM TripAssignment a "
				+ "WHERE a.departureId = :departureId "
				+ "AND a.userId = :userId", TripAssignment.class)
				.setParameter("departureId", departureId)
				.setParameter("userId", userId)
				.setMaxResults(1).getResultList();
		return assignments.isEmpty() ? null : assignments.get(0);
	}

	/**
	 * Đếm hướng dẫn viên đã phân công cho chuyến.
	 * @param departureId Mã chuyến
	 * @return Số hướng dẫn viên
	 */
	private long countGuides(Integer departureId) {
		return em.createQuery("SELECT COUNT(a) FROM TripAssignment a "
				+ "WHERE a.departureId = :departureId AND a.duty = :duty",
				Long.class)
				.setParameter("departureId", departureId)
				.setParameter("duty", IConstants.DUTY_GUIDE)
				.getSingleResult();
	}

	/**
	 * Tìm các chuyến đã phân công bị chồng lấn thời gian.
	 * @param userId Mã nhân sự
	 * @param departure Chuyến đang phân công
	 * @return Chuyến trùng và khoảng thời gian trùng
	 */
	private List<ScheduleConflict> findConflicts(Integer userId,
			Departure departure) {
		List<Departure> others = em.createQuery("SELECT d FROM Departure d "
				+ "WHERE d.departureId IN (SELECT a.departureId "
				+ "FROM TripAssignment a WHERE a.userId = :userId) "
				+ "AND d.departureId <> :departureId "
				+ "AND d.status IN :statuses "
				+ "AND d.startAt < :endAt AND d.endAt > :startAt "
				+ "ORDER BY d.startAt, d.departureId",
				Departure.class)
				.setParameter("userId", userId)
				.setParameter("departureId", departure.getDepartureId())
				.setParameter("statuses", List.of(
						IConstants.DEPARTURE_SCHEDULED,
						IConstants.DEPARTURE_RUNNING))
				.setParameter("startAt", departure.getStartAt())
				.setParameter("endAt", departure.getEndAt())
				.getResultList();
		List<ScheduleConflict> conflicts = new ArrayList<ScheduleConflict>();
		for (Departure other : others) {
			Tour tour = em.find(Tour.class, other.getTourId());
			conflicts.add(new ScheduleConflict(
					tour == null ? "Tour #" + other.getTourId()
							: tour.getTourName(),
					other.getStartAt().isAfter(departure.getStartAt())
							? other.getStartAt() : departure.getStartAt(),
					other.getEndAt().isBefore(departure.getEndAt())
							? other.getEndAt() : departure.getEndAt()));
		}
		return conflicts;
	}

	/**
	 * Mô tả các chuyến trùng để đưa vào thông báo.
	 * @param conflicts Danh sách chuyến trùng
	 * @return Tên chuyến kèm khoảng thời gian trùng
	 */
	private String describe(List<ScheduleConflict> conflicts) {
		return conflicts.stream().map(conflict -> conflict.getTourName()
				+ " (" + conflict.getFromTime().format(DATE_TIME_FORMAT)
				+ " - " + conflict.getToTime().format(DATE_TIME_FORMAT) + ")")
				.collect(Collectors.joining("; "));
	}

	/**
	 * Tạo JSON audit cho phân công.
	 * @param assignment Phân công cần ghi nhận
	 * @return JSON mô tả phân công
	 */
	private String assignmentJson(TripAssignment assignment) {
		return "{\"departureId\":" + assignment.getDepartureId()
				+ ",\"userId\":" + assignment.getUserId()
				+ ",\"duty\":\"" + assignment.getDuty() + "\"}";
	}
}
