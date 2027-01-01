//--------------------------- MAIN ---------------------------//
//  Filename	:	DepartureServiceImpl.java
//  Purpose		:	Cai dat DepartureService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:	16/12/2026
//  Content		:	Cài findDeparture, findRunningTrips cho SOS
//  ChangedSign	:
package com.antravel.tour.service;

import com.antravel.booking.service.BookingService;
import com.antravel.booking.service.DepartureCancellationResult;
import com.antravel.account.service.AuditService;
import com.antravel.catalog.service.VehicleService;
import com.antravel.common.AbstractService;
import com.antravel.common.BusinessException;
import com.antravel.common.BusinessRules;
import com.antravel.common.IConstants;
import com.antravel.entity.Departure;
import com.antravel.entity.DmVehicle;
import com.antravel.entity.Tour;
import com.antravel.entity.UserAccount;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Cài đặt DepartureService. Người phụ trách module tour viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class DepartureServiceImpl extends AbstractService
		implements DepartureService {

	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");

	@EJB
	private BookingService bookingService;

	@EJB
	private VehicleService vehicleService;

	@EJB
	private AuditService auditService;

	@EJB
	private DepartureStateWorker departureStateWorker;

	@EJB
	private TripEventPublisher tripEventPublisher;

	// Methods ---------------------------------------------------

	@Override
	public Departure createDeparture(Departure departure, Integer creatorId) {
		return createDepartureInternal(departure, creatorId, null);
	}

	@Override
	public Departure createDeparture(Departure departure, Integer creatorId,
			Integer expectedGuestCount) {
		check(expectedGuestCount != null && expectedGuestCount > 0,
				"Số khách dự kiến phải lớn hơn 0.");
		return createDepartureInternal(departure, creatorId,
				expectedGuestCount);
	}

	private Departure createDepartureInternal(Departure departure,
			Integer creatorId, Integer expectedGuestCount) {
		check(departure != null,
				"Vui lòng nhập thông tin chuyến khởi hành.");
		UserAccount creator = requireTourCreator(creatorId);
		Tour tour = require(Tour.class, departure.getTourId(),
				"Không tìm thấy tour cần tạo chuyến.");
		// Khóa tour để không mở chuyến mới đúng lúc tour đang bị xóa
		em.find(Tour.class, tour.getTourId(),
				LockModeType.PESSIMISTIC_WRITE);
		check(Objects.equals(tour.getCreatorId(), creator.getUserId()),
				"Bạn không có quyền tạo chuyến cho tour này.");
		check(IConstants.TOUR_APPROVED.equals(tour.getStatus()),
				"Chỉ tour đã được duyệt mới được tạo chuyến.");
		check(tour.getPendingAction() == null,
				"Tour đang có yêu cầu tạm dừng hoặc xóa chờ duyệt nên chưa "
				+ "thể mở chuyến mới.");
		check(departure.getStartAt() != null
				&& departure.getEndAt() != null
				&& departure.getEndAt().isAfter(departure.getStartAt()),
				"Thời gian kết thúc phải sau thời gian khởi hành.");
		validateSchedule(departure, tour);
		check(departure.getVehicleId() != null,
				"Vui lòng chọn phương tiện.");
		DmVehicle vehicle = vehicleService.find(departure.getVehicleId());
		check(vehicle != null && !Boolean.TRUE.equals(vehicle.getIsHidden())
				&& vehicleService.findUsable().stream().anyMatch(item ->
						Objects.equals(item.getVehicleId(),
								vehicle.getVehicleId())),
				"Phương tiện không tồn tại hoặc không còn hoạt động.");
		check(vehicle.getSeatCount() != null && vehicle.getSeatCount() > 0,
				"Phương tiện chưa có số chỗ hợp lệ.");
		check(expectedGuestCount == null
				|| vehicle.getSeatCount() >= expectedGuestCount,
				"Xe đã chọn không đủ chỗ cho số khách dự kiến.");
		check(departure.getAdultPrice() != null
				&& departure.getAdultPrice().signum() > 0,
				"Giá người lớn phải lớn hơn 0.");
		check(departure.getAdultPrice().compareTo(TourRules.MAX_PRICE) <= 0,
				"Giá người lớn không được vượt quá 1.000.000.000 ₫.");
		check(departure.getChildRate() != null
				&& departure.getChildRate().compareTo(BigDecimal.ZERO) >= 0
				&& departure.getChildRate()
						.compareTo(new BigDecimal("100")) <= 0,
				"Tỷ lệ giá trẻ em phải từ 0 đến 100%.");
		validatePickup(departure);
		// Khóa xe để hai người không cùng xếp một xe vào cùng thời điểm
		em.find(DmVehicle.class, vehicle.getVehicleId(),
				LockModeType.PESSIMISTIC_WRITE);
		check(!hasVehicleConflict(departure),
				"Phương tiện đã được xếp cho một chuyến khác trong khoảng thời gian này.");
		check(!hasDriverConflict(departure),
				"Tài xế này đã được xếp cho một chuyến khác trong khoảng thời gian này.");

		Departure saved = new Departure();
		saved.setTourId(tour.getTourId());
		saved.setVehicleId(vehicle.getVehicleId());
		saved.setStartAt(departure.getStartAt());
		saved.setEndAt(departure.getEndAt());
		saved.setAdultPrice(departure.getAdultPrice());
		saved.setChildRate(departure.getChildRate());
		saved.setSeatCount(vehicle.getSeatCount());
		saved.setMeetingPoint(departure.getMeetingPoint());
		saved.setDriverName(departure.getDriverName());
		saved.setDriverPhone(departure.getDriverPhone());
		saved.setStatus(IConstants.DEPARTURE_SCHEDULED);
		em.persist(saved);
		em.flush();
		auditService.writeLog(creatorId, "TOUR", IConstants.ACTION_INSERT,
				String.valueOf(saved.getDepartureId()), null,
				departureJson(saved));
		return saved;
	}

	// [LIÊN KẾT CHỨC NĂNG - LOAN] VehicleService cung cấp xe hoạt động và
	// đã sắp theo ưu tiên; dịch vụ tour lọc tiếp theo ghế và lịch khởi hành.
	@Override
	public List<DmVehicle> findAvailableVehicles(LocalDateTime startAt,
			LocalDateTime endAt, Integer requiredSeats) {
		check(startAt != null && endAt != null && endAt.isAfter(startAt),
				"Thời gian khởi hành và kết thúc không hợp lệ.");
		check(requiredSeats == null || requiredSeats > 0,
				"Số ghế cần tìm phải lớn hơn 0.");

		List<DmVehicle> matchingVehicles = vehicleService.findUsable().stream()
				.filter(vehicle -> requiredSeats == null
						|| vehicle.getSeatCount() != null
						&& vehicle.getSeatCount() >= requiredSeats)
				.collect(Collectors.toList());
		if (matchingVehicles.isEmpty()) {
			return matchingVehicles;
		}
		List<Integer> vehicleIds = matchingVehicles.stream()
				.map(DmVehicle::getVehicleId)
				.collect(Collectors.toList());
		List<Integer> conflicts = findConflictingVehicleIds(vehicleIds,
				startAt, endAt);
		return matchingVehicles.stream()
				.filter(vehicle -> !conflicts.contains(vehicle.getVehicleId()))
				.collect(Collectors.toList());
	}

	@Override
	public List<Departure> findDepartures(Integer tourId) {
		check(tourId != null, "Vui lòng chọn tour.");
		require(Tour.class, tourId, "Không tìm thấy tour.");
		return em.createQuery("SELECT d FROM Departure d "
				+ "WHERE d.tourId = :tourId "
				+ "ORDER BY d.startAt ASC, d.departureId ASC",
				Departure.class)
				.setParameter("tourId", tourId).getResultList();
	}

	@Override
	public Departure findDeparture(Integer departureId) {
		return require(Departure.class, departureId, "Không tìm thấy chuyến");
	}

	@Override
	public int countFreeSeats(Integer departureId) {
		require(Departure.class, departureId, "Không tìm thấy chuyến.");
		return bookingService.countFreeSeatsForDeparture(departureId);
	}

	@Override
	public void cancelDeparture(Integer departureId, Integer creatorId,
			String reason) {
		UserAccount creator = requireTourCreator(creatorId);
		Departure departure = require(Departure.class, departureId,
				"Không tìm thấy chuyến cần hủy.");
		Tour tour = require(Tour.class, departure.getTourId(),
				"Không tìm thấy tour của chuyến.");
		check(Objects.equals(tour.getCreatorId(), creator.getUserId()),
				"Bạn không có quyền hủy chuyến này.");
		check(!blank(reason), "Vui lòng nhập lý do hủy chuyến.");
		check(reason.trim().length() >= TourRules.MIN_CANCEL_REASON_LENGTH,
				"Lý do hủy chuyến phải có ít nhất 5 ký tự vì sẽ được gửi "
				+ "cho khách.");
		// Lấy người nhận trước, vì sau khi hủy các đơn không còn xác nhận
		Set<Integer> audience = tripEventPublisher.findAudience(departureId);
		departureStateWorker.cancelScheduledDeparture(departureId,
				creatorId, reason.trim());
		DepartureCancellationResult result = bookingService.cancelByDeparture(
				departureId, reason.trim(), creatorId);
		tripEventPublisher.dispatch(new TripEvent(TripEvent.STATUS,
				departureId, "Chuyến khởi hành đã bị hủy",
				"Lý do: " + reason.trim(), audience));
		if (result.getErrorCount() > 0) {
			StringBuilder details = new StringBuilder(
					"Chuyến đã được đánh dấu hủy. ")
					.append(result.getSummaryMessage());
			for (DepartureCancellationResult.BookingCancellationError error
					: result.getErrors()) {
				details.append(" Đơn #").append(error.getBookingId())
						.append(": ").append(error.getReason()).append(".");
			}
			throw new BusinessException(details.toString());
		}
	}

	@Override
	public List<Departure> findRunningTrips(Integer customerId) {
		List<Departure> running = em.createQuery("SELECT d FROM Departure d"
				+ " WHERE d.status = :status ORDER BY d.startAt DESC",
				Departure.class)
				.setParameter("status", IConstants.DEPARTURE_RUNNING)
				.getResultList();
		List<Departure> mine = new ArrayList<Departure>();
		for (Departure d : running) {
			if (bookingService.hasConfirmedBooking(customerId,
					d.getDepartureId())) {
				mine.add(d);
			}
		}
		return mine;
	}

	@Override
	public List<Departure> findConfirmedDepartures(Integer customerId) {
		UserAccount customer = customerId == null
				? null : em.find(UserAccount.class, customerId);
		check(customer != null
				&& IConstants.USER_ACTIVE.equals(customer.getStatus())
				&& IConstants.ROLE_CUSTOMER.equals(customer.getRoleName()),
				"Bạn không có quyền xem các chuyến đã đặt.");
		List<Departure> departures = em.createQuery(
				"SELECT d FROM Departure d "
				+ "WHERE d.status IN :statuses "
				+ "ORDER BY d.startAt ASC, d.departureId ASC",
				Departure.class)
				.setParameter("statuses", List.of(
						IConstants.DEPARTURE_SCHEDULED,
						IConstants.DEPARTURE_RUNNING))
				.getResultList();
		List<Departure> mine = new ArrayList<Departure>();
		for (Departure departure : departures) {
			if (bookingService.hasConfirmedBooking(customerId,
					departure.getDepartureId())) {
				mine.add(departure);
			}
		}
		return mine;
	}

	/**
	 * Kiểm tra tài khoản người tạo tour đang hoạt động.
	 * @param creatorId Mã người dùng
	 * @return Tài khoản hợp lệ
	 */
	private UserAccount requireTourCreator(Integer creatorId) {
		UserAccount creator = creatorId == null
				? null : em.find(UserAccount.class, creatorId);
		check(creator != null
				&& IConstants.USER_ACTIVE.equals(creator.getStatus())
				&& IConstants.ROLE_OPERATOR.equals(
						creator.getRoleName()),
				"Bạn không có quyền thực hiện thao tác này.");
		return creator;
	}

	/**
	 * Lịch chuyến phải còn kịp nhận đặt chỗ và khớp số ngày của tour.
	 * @param departure Chuyến cần tạo
	 * @param tour Tour của chuyến
	 */
	private void validateSchedule(Departure departure, Tour tour) {
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		check(departure.getStartAt().isAfter(
				now.plusHours(BusinessRules.BOOKING_CLOSE_HOURS)),
				"Thời gian khởi hành phải cách hiện tại hơn "
				+ BusinessRules.BOOKING_CLOSE_HOURS
				+ " giờ, vì khách không thể đặt chỗ sát giờ đi.");
		check(departure.getStartAt().isBefore(
				now.plusDays(TourRules.MAX_DEPARTURE_ADVANCE_DAYS)),
				"Chỉ được mở chuyến trong vòng 2 năm tới.");
		long days = ChronoUnit.DAYS.between(
				departure.getStartAt().toLocalDate(),
				departure.getEndAt().toLocalDate()) + 1;
		check(tour.getDurationDays() != null
				&& days == tour.getDurationDays(),
				"Tour kéo dài " + tour.getDurationDays()
				+ " ngày nhưng lịch chuyến đang là " + days
				+ " ngày. Vui lòng chọn lại thời gian kết thúc.");
	}

	/**
	 * Chuẩn hóa và kiểm tra điểm tập trung, tài xế.
	 * @param departure Chuyến cần tạo
	 */
	private void validatePickup(Departure departure) {
		String meetingPoint = normalize(departure.getMeetingPoint());
		String driverName = normalize(departure.getDriverName());
		String driverPhone = normalize(departure.getDriverPhone());
		if (driverPhone != null) {
			driverPhone = driverPhone.replaceAll("[\\s.-]", "");
		}
		check(meetingPoint != null, "Vui lòng nhập điểm tập trung.");
		check(meetingPoint.length() <= 255,
				"Điểm tập trung không được vượt quá 255 ký tự.");
		check((driverName == null) == (driverPhone == null),
				"Vui lòng nhập đủ cả tên và số điện thoại tài xế, hoặc bỏ "
				+ "trống cả hai.");
		check(driverName == null || driverName.length() <= 100,
				"Tên tài xế không được vượt quá 100 ký tự.");
		check(driverPhone == null
				|| driverPhone.matches(TourRules.PHONE_PATTERN),
				"Số điện thoại tài xế phải gồm 10 chữ số và bắt đầu bằng 0.");
		departure.setMeetingPoint(meetingPoint);
		departure.setDriverName(driverName);
		departure.setDriverPhone(driverPhone);
	}

	/**
	 * Kiểm tra tài xế (nhận biết qua số điện thoại) có bị trùng chuyến.
	 * @param departure Chuyến cần tạo
	 * @return true nếu tài xế đã có chuyến chồng lịch
	 */
	private boolean hasDriverConflict(Departure departure) {
		if (departure.getDriverPhone() == null) {
			return false;
		}
		return em.createQuery("SELECT COUNT(d) FROM Departure d "
				+ "WHERE d.driverPhone = :driverPhone "
				+ "AND d.status IN :statuses "
				+ "AND d.startAt < :endAt AND d.endAt > :startAt",
				Long.class)
				.setParameter("driverPhone", departure.getDriverPhone())
				.setParameter("statuses", List.of(
						IConstants.DEPARTURE_SCHEDULED,
						IConstants.DEPARTURE_RUNNING))
				.setParameter("startAt", departure.getStartAt())
				.setParameter("endAt", departure.getEndAt())
				.getSingleResult() > 0;
	}

	/**
	 * Kiểm tra phương tiện không bị xếp trùng chuyến.
	 * @param departure Thông tin chuyến cần tạo
	 * @return true nếu không có chuyến bị trùng
	 */
	private boolean hasVehicleConflict(Departure departure) {
		return !findConflictingVehicleIds(
				List.of(departure.getVehicleId()), departure.getStartAt(),
				departure.getEndAt()).isEmpty();
	}

	private List<Integer> findConflictingVehicleIds(List<Integer> vehicleIds,
			LocalDateTime startAt, LocalDateTime endAt) {
		if (vehicleIds.isEmpty()) {
			return List.of();
		}
		return em.createQuery("SELECT DISTINCT d.vehicleId FROM Departure d "
				+ "WHERE d.vehicleId IN :vehicleIds "
				+ "AND d.status IN :statuses "
				+ "AND d.startAt < :endAt AND d.endAt > :startAt",
				Integer.class)
				.setParameter("vehicleIds", vehicleIds)
				.setParameter("statuses", List.of(
						IConstants.DEPARTURE_SCHEDULED,
						IConstants.DEPARTURE_RUNNING))
				.setParameter("startAt", startAt)
				.setParameter("endAt", endAt)
				.getResultList();
	}

	/**
	 * Chuẩn hóa trường văn bản tùy chọn.
	 * @param value Giá trị đầu vào
	 * @return Giá trị đã bỏ khoảng trắng thừa hoặc null
	 */
	private String normalize(String value) {
		return value == null || value.trim().isEmpty()
				? null : value.trim();
	}

	/**
	 * Kiểm tra chuỗi rỗng.
	 * @param value Chuỗi cần kiểm tra
	 * @return true nếu chuỗi rỗng
	 */
	private boolean blank(String value) {
		return value == null || value.trim().isEmpty();
	}

	/**
	 * Tạo JSON audit cho chuyến.
	 * @param departure Chuyến cần ghi nhận
	 * @return Dữ liệu JSON
	 */
	private String departureJson(Departure departure) {
		return "{\"tourId\":" + departure.getTourId()
				+ ",\"vehicleId\":" + departure.getVehicleId()
				+ ",\"startAt\":\"" + departure.getStartAt()
				+ "\",\"endAt\":\"" + departure.getEndAt()
				+ "\",\"seatCount\":" + departure.getSeatCount()
				+ ",\"status\":\"" + departure.getStatus() + "\"}";
	}
}
