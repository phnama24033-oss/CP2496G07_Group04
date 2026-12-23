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
import com.antravel.common.IConstants;
import com.antravel.entity.Departure;
import com.antravel.entity.DmVehicle;
import com.antravel.entity.Tour;
import com.antravel.entity.UserAccount;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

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
		check(departure != null,
				"Vui lòng nhập thông tin chuyến khởi hành.");
		UserAccount creator = requireTourCreator(creatorId);
		Tour tour = require(Tour.class, departure.getTourId(),
				"Không tìm thấy tour cần tạo chuyến.");
		check(Objects.equals(tour.getCreatorId(), creator.getUserId()),
				"Bạn không có quyền tạo chuyến cho tour này.");
		check(IConstants.TOUR_APPROVED.equals(tour.getStatus()),
				"Chỉ tour đã được duyệt mới được tạo chuyến.");
		check(departure.getStartAt() != null
				&& departure.getEndAt() != null
				&& departure.getEndAt().isAfter(departure.getStartAt()),
				"Thời gian kết thúc phải sau thời gian khởi hành.");
		check(departure.getStartAt().isAfter(
				LocalDateTime.now(BUSINESS_ZONE)),
				"Thời gian khởi hành phải ở tương lai.");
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
		check(departure.getAdultPrice() != null
				&& departure.getAdultPrice().compareTo(BigDecimal.ZERO) >= 0,
				"Giá người lớn phải lớn hơn hoặc bằng 0.");
		check(departure.getChildRate() != null
				&& departure.getChildRate().compareTo(BigDecimal.ZERO) >= 0
				&& departure.getChildRate()
						.compareTo(new BigDecimal("100")) <= 0,
				"Tỷ lệ giá trẻ em phải từ 0 đến 100%.");
		check(!hasVehicleConflict(departure),
				"Phương tiện đã được xếp cho một chuyến khác trong khoảng thời gian này.");

		Departure saved = new Departure();
		saved.setTourId(tour.getTourId());
		saved.setVehicleId(vehicle.getVehicleId());
		saved.setStartAt(departure.getStartAt());
		saved.setEndAt(departure.getEndAt());
		saved.setAdultPrice(departure.getAdultPrice());
		saved.setChildRate(departure.getChildRate());
		saved.setSeatCount(vehicle.getSeatCount());
		saved.setMeetingPoint(normalize(departure.getMeetingPoint()));
		saved.setDriverName(normalize(departure.getDriverName()));
		saved.setDriverPhone(normalize(departure.getDriverPhone()));
		saved.setStatus(IConstants.DEPARTURE_SCHEDULED);
		em.persist(saved);
		em.flush();
		auditService.writeLog(creatorId, "TOUR", IConstants.ACTION_INSERT,
				String.valueOf(saved.getDepartureId()), null,
				departureJson(saved));
		return saved;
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
				&& (IConstants.ROLE_TOUR_CREATOR.equals(
						creator.getRoleName())
				|| IConstants.ROLE_OPERATOR.equals(
						creator.getRoleName())),
				"Bạn không có quyền thực hiện thao tác này.");
		return creator;
	}

	/**
	 * Kiểm tra phương tiện không bị xếp trùng chuyến.
	 * @param departure Thông tin chuyến cần tạo
	 * @return true nếu không có chuyến bị trùng
	 */
	private boolean hasVehicleConflict(Departure departure) {
		Long conflicts = em.createQuery(
				"SELECT COUNT(d) FROM Departure d "
				+ "WHERE d.vehicleId = :vehicleId "
				+ "AND d.status IN :statuses "
				+ "AND d.startAt < :endAt AND d.endAt > :startAt",
				Long.class)
				.setParameter("vehicleId", departure.getVehicleId())
				.setParameter("statuses", List.of(
						IConstants.DEPARTURE_SCHEDULED,
						IConstants.DEPARTURE_RUNNING))
				.setParameter("startAt", departure.getStartAt())
				.setParameter("endAt", departure.getEndAt())
				.getSingleResult();
		return conflicts > 0;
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
