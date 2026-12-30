//--------------------------- MAIN ---------------------------//
//  Filename	:	FieldServiceImpl.java
//  Purpose		:	Cai dat FieldService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.service;

import com.antravel.account.service.AuditService;
import com.antravel.booking.service.BookingService;
import com.antravel.common.AbstractService;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.entity.Attendance;
import com.antravel.entity.Departure;
import com.antravel.entity.Passenger;
import com.antravel.entity.StopCheckin;
import com.antravel.entity.Tour;
import com.antravel.entity.TourStop;
import com.antravel.entity.TripAssignment;
import com.antravel.entity.TripLocation;
import com.antravel.entity.UserAccount;
import com.antravel.support.service.NoticeService;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Cài đặt FieldService. Người phụ trách module tour viết code trong file này.
 * @author Project Team
 */
@Stateless
public class FieldServiceImpl extends AbstractService
		implements FieldService {

	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");
	private static final long DELAY_NOTICE_MINUTES = 10;
	private static final DateTimeFormatter DATE_TIME_FORMAT =
			DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

	@EJB
	private AuditService auditService;

	@EJB
	private BookingService bookingService;

	@EJB
	private NoticeService noticeService;

	@EJB
	private TripEventPublisher tripEventPublisher;

	// Methods ---------------------------------------------------

	@Override
	public void startTour(Integer departureId, Integer guideId) {
		Departure departure = requireGuideDeparture(departureId, guideId);
		check(IConstants.DEPARTURE_SCHEDULED.equals(departure.getStatus()),
				"Chỉ chuyến đang lên lịch mới có thể bắt đầu.");
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		checkStartTime(departure, now);
		int updated = em.createQuery("UPDATE Departure d "
				+ "SET d.status = :running, d.startedAt = :startedAt "
				+ "WHERE d.departureId = :departureId "
				+ "AND d.status = :scheduled")
				.setParameter("running", IConstants.DEPARTURE_RUNNING)
				.setParameter("startedAt", now)
				.setParameter("departureId", departureId)
				.setParameter("scheduled", IConstants.DEPARTURE_SCHEDULED)
				.executeUpdate();
		check(updated == 1, "Trạng thái chuyến đã thay đổi. Vui lòng tải lại.");
		auditService.writeLog(guideId, "TOUR", IConstants.ACTION_UPDATE,
				String.valueOf(departureId),
				departureJson(departure, IConstants.DEPARTURE_SCHEDULED),
				departureJson(departure, IConstants.DEPARTURE_RUNNING));
		noticeService.notifyDeparture(departureId, guideId,
				IConstants.NOTICE_GENERAL, "Tour đã bắt đầu",
				"Chuyến tour của bạn đã bắt đầu. Hãy theo dõi thông tin chuyến.");
		tripEventPublisher.publishAfterCommit(TripEvent.STATUS, departureId,
				"Tour đã bắt đầu", "Chuyến đang chạy.");
	}

	@Override
	public void recordLocation(Integer departureId, Integer guideId,
			BigDecimal latitude, BigDecimal longitude) {
		Departure departure = requireGuideDeparture(departureId, guideId);
		check(IConstants.DEPARTURE_RUNNING.equals(departure.getStatus()),
				"Chỉ ghi nhận GPS khi tour đang chạy.");
		validateCoordinates(latitude, longitude);
		TripLocation location = new TripLocation();
		location.setDepartureId(departureId);
		location.setLatitude(latitude);
		location.setLongitude(longitude);
		location.setRecordedAt(LocalDateTime.now(BUSINESS_ZONE));
		em.persist(location);
		tripEventPublisher.publishAfterCommit(TripEvent.LOCATION, departureId,
				null, null);
	}

	@Override
	public StopCheckin checkIn(Integer departureId, Integer stopId,
			Integer guideId, BigDecimal latitude, BigDecimal longitude,
			String note) {
		Departure departure = requireGuideDeparture(departureId, guideId);
		// Khóa chuyến để tác vụ nhắc không chen vào giữa lúc check-in
		em.find(Departure.class, departureId, LockModeType.PESSIMISTIC_WRITE);
		check(IConstants.DEPARTURE_RUNNING.equals(departure.getStatus()),
				"Chỉ có thể check-in khi tour đang chạy.");
		TourStop stop = requireStop(departure, stopId);
		check(findCheckin(departureId, stopId) == null,
				"Điểm dừng này đã được check-in.");
		check((latitude == null && longitude == null)
				|| (latitude != null && longitude != null),
				"Vui lòng gửi đủ vĩ độ và kinh độ.");
		if (latitude != null) {
			validateCoordinates(latitude, longitude);
		}

		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		long delayMinutes = 0;
		if (stop.getPlannedTime() != null && stop.getDayNumber() != null) {
			LocalDateTime planned = departure.getStartAt().toLocalDate()
					.plusDays(stop.getDayNumber() - 1L)
					.atTime(stop.getPlannedTime());
			delayMinutes = Math.max(0, Duration.between(planned, now)
					.toMinutes());
		}

		StopCheckin checkin = new StopCheckin();
		checkin.setDepartureId(departureId);
		checkin.setStopId(stopId);
		checkin.setCheckedAt(now);
		checkin.setLatitude(latitude);
		checkin.setLongitude(longitude);
		checkin.setDelayMinutes((int) Math.min(Integer.MAX_VALUE,
				delayMinutes));
		checkin.setNote(normalize(note));
		em.persist(checkin);
		closeReminders(departure, stop);
		if (delayMinutes > DELAY_NOTICE_MINUTES) {
			String title = "Đoàn đang trễ lịch trình";
			String content = "Đoàn đến một điểm dừng trễ " + delayMinutes
					+ " phút so với kế hoạch.";
			noticeService.notifyDeparture(departureId, guideId,
					IConstants.NOTICE_DELAY, title, content);
			tripEventPublisher.publishAfterCommit(TripEvent.CHECKIN,
					departureId, title, content);
		} else {
			tripEventPublisher.publishAfterCommit(TripEvent.CHECKIN,
					departureId, null, null);
		}
		return checkin;
	}

	/**
	 * Lời nhắc của điểm vừa check-in và các điểm trước đó không còn cần nữa.
	 * @param departure Chuyến
	 * @param checked Điểm vừa check-in
	 */
	private void closeReminders(Departure departure, TourStop checked) {
		List<String> titles = em.createQuery("SELECT s FROM TourStop s "
				+ "WHERE s.tourId = :tourId AND (s.dayNumber < :dayNumber "
				+ "OR (s.dayNumber = :dayNumber "
				+ "AND s.stopOrder <= :stopOrder))", TourStop.class)
				.setParameter("tourId", departure.getTourId())
				.setParameter("dayNumber", checked.getDayNumber())
				.setParameter("stopOrder", checked.getStopOrder())
				.getResultList().stream()
				.map(TripStop::reminderTitle).toList();
		noticeService.closeReminders(departure.getDepartureId(),
				IConstants.NOTICE_DELAY, titles);
	}

	@Override
	public void reportChange(Integer departureId, Integer guideId,
			String noticeType, String content) {
		Departure departure = requireGuideDeparture(departureId, guideId);
		check(IConstants.DEPARTURE_RUNNING.equals(departure.getStatus()),
				"Chỉ có thể gửi thông báo khi tour đang chạy.");
		check(isAllowedNoticeType(noticeType),
				"Loại thông báo không hợp lệ.");
		String message = normalize(content);
		check(message != null && message.length() <= 1000,
				"Thông báo phải có nội dung và không quá 1.000 ký tự.");
		noticeService.notifyDeparture(departureId, guideId, noticeType,
				noticeTitle(noticeType), message);
		tripEventPublisher.publishAfterCommit(TripEvent.NOTICE, departureId,
				noticeTitle(noticeType), message);
	}

	@Override
	public void markAttendance(Integer passengerId, Integer stopId,
			boolean present) {
		throw new BusinessException(
				"Không thể điểm danh khi chưa xác thực chuyến và hướng dẫn viên.");
	}

	@Override
	public void markAttendance(Integer departureId, Integer passengerId,
			Integer stopId, boolean present, Integer guideId) {
		Departure departure = requireGuideDeparture(departureId, guideId);
		check(IConstants.DEPARTURE_RUNNING.equals(departure.getStatus()),
				"Chỉ điểm danh khi tour đang chạy.");
		requireStop(departure, stopId);
		check(bookingService.findPassengers(departureId).stream()
				.anyMatch(passenger -> Objects.equals(
						passenger.getPassengerId(), passengerId)),
				"Hành khách không thuộc chuyến này hoặc chưa xác nhận đơn.");

		Attendance attendance = findAttendance(passengerId, stopId);
		if (attendance == null) {
			attendance = new Attendance();
			attendance.setPassengerId(passengerId);
			attendance.setStopId(stopId);
			em.persist(attendance);
		}
		attendance.setIsPresent(present);
		attendance.setCheckedAt(LocalDateTime.now(BUSINESS_ZONE));
	}

	@Override
	public List<Attendance> findAttendance(Integer departureId,
			Integer stopId, Integer actorId) {
		Departure departure = requireAuthorizedDeparture(departureId, actorId);
		requireStop(departure, stopId);
		List<Integer> passengerIds = bookingService.findPassengers(departureId)
				.stream().map(Passenger::getPassengerId).toList();
		if (passengerIds.isEmpty()) {
			return new ArrayList<Attendance>();
		}
		return em.createQuery("SELECT a FROM Attendance a "
				+ "WHERE a.stopId = :stopId "
				+ "AND a.passengerId IN :passengerIds "
				+ "ORDER BY a.passengerId", Attendance.class)
				.setParameter("stopId", stopId)
				.setParameter("passengerIds", passengerIds)
				.getResultList();
	}

	@Override
	public void finishTour(Integer departureId, Integer guideId) {
		Departure departure = requireGuideDeparture(departureId, guideId);
		if (IConstants.DEPARTURE_FINISHED.equals(departure.getStatus())) {
			return;
		}
		check(IConstants.DEPARTURE_RUNNING.equals(departure.getStatus()),
				"Chỉ chuyến đang chạy mới có thể kết thúc.");
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		int updated = em.createQuery("UPDATE Departure d "
				+ "SET d.status = :finished, d.finishedAt = :finishedAt "
				+ "WHERE d.departureId = :departureId "
				+ "AND d.status = :running")
				.setParameter("finished", IConstants.DEPARTURE_FINISHED)
				.setParameter("finishedAt", now)
				.setParameter("departureId", departureId)
				.setParameter("running", IConstants.DEPARTURE_RUNNING)
				.executeUpdate();
		if (updated == 0) {
			em.refresh(departure);
			if (IConstants.DEPARTURE_FINISHED.equals(departure.getStatus())) {
				return;
			}
		}
		check(updated == 1, "Trạng thái chuyến đã thay đổi. Vui lòng tải lại.");
		auditService.writeLog(guideId, "TOUR", IConstants.ACTION_UPDATE,
				String.valueOf(departureId),
				departureJson(departure, IConstants.DEPARTURE_RUNNING),
				departureJson(departure, IConstants.DEPARTURE_FINISHED));
		noticeService.notifyDeparture(departureId, guideId,
				IConstants.NOTICE_REVIEW_REMINDER, "Mời bạn đánh giá tour",
				"Tour đã kết thúc. Cảm ơn bạn đã đồng hành cùng chúng tôi.");
		tripEventPublisher.publishAfterCommit(TripEvent.STATUS, departureId,
				"Tour đã kết thúc", "Chuyến đã hoàn thành.");
	}

	@Override
	public List<StopCheckin> findCheckins(Integer departureId) {
		throw new BusinessException(
				"Vui lòng xác thực người xem trước khi tải tiến độ tour.");
	}

	@Override
	public List<StopCheckin> findCheckins(Integer departureId,
			Integer actorId) {
		requireAuthorizedDeparture(departureId, actorId);
		return queryCheckins(departureId);
	}

	@Override
	public List<StopCheckin> findCustomerCheckins(Integer departureId,
			Integer customerId) {
		requireCustomerBooking(departureId, customerId);
		return queryCheckins(departureId);
	}

	/**
	 * Tải tiến độ điểm dừng của một chuyến.
	 * @param departureId Mã chuyến
	 * @return Danh sách check-in
	 */
	private List<StopCheckin> queryCheckins(Integer departureId) {
		return em.createQuery("SELECT c FROM StopCheckin c "
				+ "WHERE c.departureId = :departureId "
				+ "ORDER BY c.checkedAt ASC, c.stopId ASC",
				StopCheckin.class)
				.setParameter("departureId", departureId)
				.getResultList();
	}

	@Override
	public List<TripLocation> findTrack(Integer departureId) {
		throw new BusinessException(
				"Vui lòng xác thực người xem trước khi tải lịch sử GPS.");
	}

	@Override
	public List<TripLocation> findTrack(Integer departureId,
			Integer actorId) {
		requireAuthorizedDeparture(departureId, actorId);
		return queryTrack(departureId);
	}

	@Override
	public List<TripLocation> findCustomerTrack(Integer departureId,
			Integer customerId) {
		requireCustomerBooking(departureId, customerId);
		return queryTrack(departureId);
	}

	/**
	 * Tải các vị trí đã ghi nhận của một chuyến.
	 * @param departureId Mã chuyến
	 * @return Danh sách vị trí
	 */
	private List<TripLocation> queryTrack(Integer departureId) {
		return em.createQuery("SELECT l FROM TripLocation l "
				+ "WHERE l.departureId = :departureId "
				+ "ORDER BY l.recordedAt ASC, l.locationId ASC",
				TripLocation.class)
				.setParameter("departureId", departureId)
				.getResultList();
	}

	/**
	 * Xác thực khách có đơn đã xác nhận cho chuyến.
	 * @param departureId Mã chuyến
	 * @param customerId Mã khách hàng
	 */
	private void requireCustomerBooking(Integer departureId,
			Integer customerId) {
		UserAccount customer = customerId == null
				? null : em.find(UserAccount.class, customerId);
		check(customer != null
				&& IConstants.USER_ACTIVE.equals(customer.getStatus())
				&& IConstants.ROLE_CUSTOMER.equals(customer.getRoleName())
				&& bookingService.hasConfirmedBooking(customerId, departureId),
				"Bạn không có quyền theo dõi chuyến này.");
	}

	@Override
	public List<Departure> findRunning(Integer creatorId) {
		UserAccount viewer = creatorId == null
				? null : em.find(UserAccount.class, creatorId);
		if (viewer != null
				&& IConstants.USER_ACTIVE.equals(viewer.getStatus())
				&& IConstants.ROLE_ADMIN.equals(viewer.getRoleName())) {
			// Quản trị viên xem mọi chuyến đang chạy (chỉ đọc)
			return em.createQuery("SELECT d FROM Departure d "
					+ "WHERE d.status = :running ORDER BY d.startAt ASC",
					Departure.class)
					.setParameter("running", IConstants.DEPARTURE_RUNNING)
					.getResultList();
		}
		UserAccount creator = requireTourCreator(creatorId);
		return em.createQuery("SELECT d FROM Departure d "
				+ "WHERE d.status = :running "
				+ "AND d.tourId IN (SELECT t.tourId FROM Tour t "
				+ "WHERE t.creatorId = :creatorId) "
				+ "ORDER BY d.startAt ASC", Departure.class)
				.setParameter("running", IConstants.DEPARTURE_RUNNING)
				.setParameter("creatorId", creator.getUserId())
				.getResultList();
	}

	@Override
	public List<Object[]> findDelayReport(LocalDateTime fromTime,
			LocalDateTime toTime) {
		// Implementation go here
		throw notImplemented();
	}

	/**
	 * Chỉ cho bắt đầu trong khoảng từ vài giờ trước giờ khởi hành đến trước
	 * giờ kết thúc, tránh bấm nhầm chuyến của ngày khác.
	 * @param departure Chuyến cần bắt đầu
	 * @param now Thời điểm hiện tại
	 */
	private void checkStartTime(Departure departure, LocalDateTime now) {
		check(departure.getStartAt() != null && departure.getEndAt() != null,
				"Chuyến chưa có thời gian khởi hành hoặc kết thúc hợp lệ.");
		LocalDateTime openAt = departure.getStartAt()
				.minusHours(TourRules.START_EARLY_HOURS);
		check(!now.isBefore(openAt),
				"Chưa đến giờ bắt đầu chuyến. Bạn có thể bắt đầu từ "
				+ openAt.format(DATE_TIME_FORMAT) + ", tức "
				+ TourRules.START_EARLY_HOURS
				+ " giờ trước giờ khởi hành.");
		check(now.isBefore(departure.getEndAt()),
				"Chuyến đã quá thời gian kết thúc ("
				+ departure.getEndAt().format(DATE_TIME_FORMAT)
				+ ") nên không thể bắt đầu.");
	}

	/**
	 * Xác thực hướng dẫn viên được giao cho chuyến.
	 * @param departureId Mã chuyến
	 * @param guideId Mã hướng dẫn viên
	 * @return Chuyến hợp lệ
	 */
	private Departure requireGuideDeparture(Integer departureId,
			Integer guideId) {
		UserAccount guide = guideId == null
				? null : em.find(UserAccount.class, guideId);
		check(guide != null && IConstants.USER_ACTIVE.equals(guide.getStatus())
				&& IConstants.ROLE_GUIDE.equals(guide.getRoleName()),
				"Bạn không có quyền thực hiện thao tác hướng dẫn viên.");
		Departure departure = require(Departure.class, departureId,
				"Không tìm thấy chuyến.");
		TripAssignment assignment = findGuideAssignment(departureId, guideId);
		check(assignment != null,
				"Bạn chưa được phân công hướng dẫn chuyến này.");
		return departure;
	}

	/**
	 * Xác thực người xem là hướng dẫn viên được giao hoặc chủ tour.
	 * @param departureId Mã chuyến
	 * @param actorId Mã người xem
	 * @return Chuyến hợp lệ
	 */
	private Departure requireAuthorizedDeparture(Integer departureId,
			Integer actorId) {
		UserAccount actor = actorId == null
				? null : em.find(UserAccount.class, actorId);
		check(actor != null && IConstants.USER_ACTIVE.equals(actor.getStatus()),
				"Không tìm thấy tài khoản đang hoạt động.");
		Departure departure = require(Departure.class, departureId,
				"Không tìm thấy chuyến.");
		if (IConstants.ROLE_GUIDE.equals(actor.getRoleName())) {
			check(findGuideAssignment(departureId, actorId) != null,
					"Bạn chưa được phân công hướng dẫn chuyến này.");
			return departure;
		}
		if (IConstants.ROLE_ADMIN.equals(actor.getRoleName())) {
			return departure;
		}
		check(IConstants.ROLE_OPERATOR.equals(actor.getRoleName()),
				"Bạn không có quyền xem dữ liệu chuyến.");
		Tour tour = require(Tour.class, departure.getTourId(),
				"Không tìm thấy tour của chuyến.");
		check(Objects.equals(tour.getCreatorId(), actorId),
				"Bạn không có quyền xem dữ liệu chuyến này.");
		return departure;
	}

	/**
	 * Xác thực tài khoản người tạo tour đang hoạt động.
	 * @param creatorId Mã người tạo
	 * @return Tài khoản hợp lệ
	 */
	private UserAccount requireTourCreator(Integer creatorId) {
		UserAccount creator = creatorId == null
				? null : em.find(UserAccount.class, creatorId);
		check(creator != null
				&& IConstants.USER_ACTIVE.equals(creator.getStatus())
				&& IConstants.ROLE_OPERATOR.equals(creator.getRoleName()),
				"Bạn không có quyền xem dashboard chuyến.");
		return creator;
	}

	/**
	 * Tìm phân công hướng dẫn viên.
	 * @param departureId Mã chuyến
	 * @param guideId Mã hướng dẫn viên
	 * @return Phân công hoặc null
	 */
	private TripAssignment findGuideAssignment(Integer departureId,
			Integer guideId) {
		List<TripAssignment> assignments = em.createQuery(
				"SELECT a FROM TripAssignment a "
				+ "WHERE a.departureId = :departureId "
				+ "AND a.userId = :guideId AND a.duty = :duty",
				TripAssignment.class)
				.setParameter("departureId", departureId)
				.setParameter("guideId", guideId)
				.setParameter("duty", IConstants.DUTY_GUIDE)
				.setMaxResults(1).getResultList();
		return assignments.isEmpty() ? null : assignments.get(0);
	}

	/**
	 * Kiểm tra điểm dừng thuộc tour của chuyến.
	 * @param departure Chuyến đang thao tác
	 * @param stopId Mã điểm dừng
	 * @return Điểm dừng hợp lệ
	 */
	private TourStop requireStop(Departure departure, Integer stopId) {
		TourStop stop = require(TourStop.class, stopId,
				"Không tìm thấy điểm dừng.");
		check(Objects.equals(stop.getTourId(), departure.getTourId()),
				"Điểm dừng không thuộc tour của chuyến này.");
		return stop;
	}

	/**
	 * Tìm bản ghi check-in của một điểm dừng.
	 * @param departureId Mã chuyến
	 * @param stopId Mã điểm dừng
	 * @return Check-in hiện có hoặc null
	 */
	private StopCheckin findCheckin(Integer departureId, Integer stopId) {
		List<StopCheckin> checkins = em.createQuery(
				"SELECT c FROM StopCheckin c "
				+ "WHERE c.departureId = :departureId "
				+ "AND c.stopId = :stopId", StopCheckin.class)
				.setParameter("departureId", departureId)
				.setParameter("stopId", stopId)
				.setMaxResults(1).getResultList();
		return checkins.isEmpty() ? null : checkins.get(0);
	}

	/**
	 * Tìm thông tin điểm danh.
	 * @param passengerId Mã hành khách
	 * @param stopId Mã điểm dừng
	 * @return Điểm danh hiện có hoặc null
	 */
	private Attendance findAttendance(Integer passengerId, Integer stopId) {
		List<Attendance> attendances = em.createQuery(
				"SELECT a FROM Attendance a "
				+ "WHERE a.passengerId = :passengerId "
				+ "AND a.stopId = :stopId", Attendance.class)
				.setParameter("passengerId", passengerId)
				.setParameter("stopId", stopId)
				.setMaxResults(1).getResultList();
		return attendances.isEmpty() ? null : attendances.get(0);
	}

	/**
	 * Kiểm tra tọa độ GPS hợp lệ.
	 * @param latitude Vĩ độ
	 * @param longitude Kinh độ
	 */
	private void validateCoordinates(BigDecimal latitude,
			BigDecimal longitude) {
		check(latitude != null && longitude != null
				&& latitude.compareTo(new BigDecimal("-90")) >= 0
				&& latitude.compareTo(new BigDecimal("90")) <= 0
				&& longitude.compareTo(new BigDecimal("-180")) >= 0
				&& longitude.compareTo(new BigDecimal("180")) <= 0,
				"Tọa độ GPS không hợp lệ.");
	}

	/**
	 * Kiểm tra loại thông báo được phép gửi.
	 * @param noticeType Loại thông báo
	 * @return true nếu hợp lệ
	 */
	private boolean isAllowedNoticeType(String noticeType) {
		return IConstants.NOTICE_DELAY.equals(noticeType)
				|| IConstants.NOTICE_SCHEDULE_CHANGE.equals(noticeType)
				|| IConstants.NOTICE_WEATHER.equals(noticeType)
				|| IConstants.NOTICE_EMERGENCY.equals(noticeType);
	}

	/**
	 * Tạo tiêu đề theo loại thông báo.
	 * @param noticeType Loại thông báo
	 * @return Tiêu đề tiếng Việt
	 */
	private String noticeTitle(String noticeType) {
		if (IConstants.NOTICE_DELAY.equals(noticeType)) {
			return "Thông báo trễ lịch trình";
		}
		if (IConstants.NOTICE_SCHEDULE_CHANGE.equals(noticeType)) {
			return "Thông báo đổi lịch";
		}
		if (IConstants.NOTICE_WEATHER.equals(noticeType)) {
			return "Thông báo thời tiết";
		}
		return "Thông báo khẩn cấp";
	}

	/**
	 * Chuẩn hóa nội dung tùy chọn.
	 * @param value Nội dung
	 * @return Chuỗi đã bỏ khoảng trắng thừa hoặc null
	 */
	private String normalize(String value) {
		return value == null || value.trim().isEmpty()
				? null : value.trim();
	}

	/**
	 * Tạo JSON audit trạng thái chuyến.
	 * @param departure Chuyến
	 * @param status Trạng thái
	 * @return JSON audit
	 */
	private String departureJson(Departure departure, String status) {
		return "{\"departureId\":" + departure.getDepartureId()
				+ ",\"status\":\"" + status + "\"}";
	}
}
