package com.antravel.tour.service;

import com.antravel.common.AbstractService;
import com.antravel.common.IConstants;
import com.antravel.content.service.ReviewService;
import com.antravel.entity.Booking;
import com.antravel.entity.CashEntry;
import com.antravel.entity.Departure;
import com.antravel.entity.Notification;
import com.antravel.entity.StopCheckin;
import com.antravel.entity.Tour;
import com.antravel.entity.TourReview;
import com.antravel.entity.TripAssignment;
import com.antravel.entity.UserAccount;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Stateless
public class GuideQueryServiceImpl extends AbstractService
		implements GuideQueryService {

	// [LIÊN KẾT CHỨC NĂNG - LOAN] Tìm đánh giá tour theo booking sau khi bảng có khóa riêng.
	@EJB
	private ReviewService reviewService;

	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");

	@Override
	public List<GuideQueryView.CommissionRow> findMyCommissions(
			Integer guideId, LocalDate month, String status) {
		requireGuide(guideId);
		List<TripAssignment> assignments = em.createQuery(
				"SELECT a FROM TripAssignment a, Departure d "
				+ "WHERE a.departureId = d.departureId "
				+ "AND a.userId = :guideId "
				+ "AND a.duty = :duty "
				+ "ORDER BY d.endAt DESC, a.departureId DESC",
				TripAssignment.class)
				.setParameter("guideId", guideId)
				.setParameter("duty", IConstants.DUTY_GUIDE)
				.getResultList();
		List<GuideQueryView.CommissionRow> result = new ArrayList<>();
		for (TripAssignment assignment : assignments) {
			Departure departure = em.find(
					Departure.class, assignment.getDepartureId());
			// Hoa hồng chỉ tính cho chuyến đã kết thúc
			if (departure == null
					|| !IConstants.DEPARTURE_FINISHED.equals(
							departure.getStatus())) continue;
			if (month != null
					&& (departure.getEndAt() == null
							|| !departure.getEndAt().toLocalDate()
									.withDayOfMonth(1).equals(
											month.withDayOfMonth(1)))) {
				continue;
		 }
		 CashEntry paid = findCommissionEntry(
					departure.getDepartureId(), guideId,
					IConstants.CASH_STATUS_PAID);
		 CashEntry pending = findCommissionEntry(
					departure.getDepartureId(), guideId,
					IConstants.CASH_STATUS_PENDING);
		 String rowStatus;
		 if (paid != null) rowStatus = "Đã chi";
		 else if (pending != null) rowStatus = "Chờ chi";
		 else if (assignment.getCommission() != null
					&& assignment.getCommission().signum() > 0) {
				rowStatus = "Đã tính";
		 } else rowStatus = "Chưa tính";
		 if (status != null && !status.isBlank()
					&& !status.equals(rowStatus)) continue;
		 boolean isNew = em.createQuery(
					"SELECT COUNT(n) FROM Notification n "
					+ "WHERE n.userId = :guideId "
					+ "AND n.departureId = :departureId "
					+ "AND n.readAt IS NULL "
					+ "AND n.title LIKE :title",
					Long.class)
					.setParameter("guideId", guideId)
					.setParameter("departureId",
							departure.getDepartureId())
					.setParameter("title", "%Hoa hồng%")
					.getSingleResult() > 0;
		 result.add(new GuideQueryView.CommissionRow(
					departure, findTourName(departure),
					assignment.getCommission() == null
							? BigDecimal.ZERO
							: assignment.getCommission(),
					rowStatus,
					paid == null ? null : paid.getEntryAt(),
					paid == null ? null : paid.getReferenceCode(),
					isNew));
	 }
	 return result;
	}

	@Override
	public GuideQueryView.CommissionSummary getMyCommissionSummary(
			Integer guideId, LocalDate month, String status) {
		requireGuide(guideId);
		List<GuideQueryView.CommissionRow> rows =
				findMyCommissions(guideId, month, status);
		BigDecimal received = BigDecimal.ZERO;
		BigDecimal pending = BigDecimal.ZERO;
		BigDecimal current = BigDecimal.ZERO;
		LocalDate nowMonth = LocalDate.now(BUSINESS_ZONE)
				.withDayOfMonth(1);
		for (GuideQueryView.CommissionRow row : rows) {
			if ("Đã chi".equals(row.getStatus())) {
				received = received.add(row.getCommission());
		 } else if ("Chờ chi".equals(row.getStatus())) {
				pending = pending.add(row.getCommission());
		 }
		 if (row.getDeparture().getEndAt() != null
					&& row.getDeparture().getEndAt().toLocalDate()
							.withDayOfMonth(1).equals(nowMonth)) {
				current = current.add(row.getCommission());
		 }
	 }
	 return new GuideQueryView.CommissionSummary(
				received, pending, current);
	}

	@Override
	public List<GuideQueryView.MonthCommission> findMonthlyCommissionChart(
			Integer guideId) {
		requireGuide(guideId);
		List<GuideQueryView.MonthCommission> result = new ArrayList<>();
		// Đọc một lần rồi chia theo tháng
		List<GuideQueryView.CommissionRow> paidRows =
				findMyCommissions(guideId, null, "Đã chi");
		LocalDate end = LocalDate.now(BUSINESS_ZONE).withDayOfMonth(1);
		for (int i = 11; i >= 0; i--) {
			LocalDate month = end.minusMonths(i);
			BigDecimal amount = BigDecimal.ZERO;
			for (GuideQueryView.CommissionRow row : paidRows) {
				if (row.getDeparture().getEndAt() != null
						&& row.getDeparture().getEndAt().toLocalDate()
								.withDayOfMonth(1).equals(month)) {
					amount = amount.add(row.getCommission());
				}
			}
		 result.add(new GuideQueryView.MonthCommission(
					String.format("%02d/%04d",
							month.getMonthValue(), month.getYear()),
					amount));
	 }
	 return result;
	}

	@Override
	public List<GuideQueryView.HistoryRow> findMyHistory(
			Integer guideId, LocalDate fromDate, LocalDate toDate,
			String tourName) {
		requireGuide(guideId);
		check(fromDate == null || toDate == null
				|| !fromDate.isAfter(toDate),
				"Từ ngày không được sau đến ngày.");
		List<TripAssignment> assignments = em.createQuery(
				"SELECT a FROM TripAssignment a, Departure d "
				+ "WHERE a.departureId = d.departureId "
				+ "AND a.userId = :guideId "
				+ "AND a.duty = :duty "
				+ "ORDER BY d.endAt DESC, a.departureId DESC",
				TripAssignment.class)
				.setParameter("guideId", guideId)
				.setParameter("duty", IConstants.DUTY_GUIDE)
				.getResultList();
		List<GuideQueryView.HistoryRow> result = new ArrayList<>();
		for (TripAssignment assignment : assignments) {
			Departure departure = em.find(
					Departure.class, assignment.getDepartureId());
			if (departure == null
					|| !IConstants.DEPARTURE_FINISHED.equals(
							departure.getStatus())) continue;
			if (fromDate != null
					&& (departure.getStartAt() == null
							|| departure.getStartAt().toLocalDate()
									.isBefore(fromDate))) continue;
			if (toDate != null
					&& (departure.getEndAt() == null
							|| departure.getEndAt().toLocalDate()
									.isAfter(toDate))) continue;
			String name = findTourName(departure);
			if (tourName != null && !tourName.trim().isEmpty()
					&& !name.toLowerCase(java.util.Locale.ROOT)
							.contains(tourName.trim().toLowerCase(
									java.util.Locale.ROOT))) continue;
			long passengerCount = countPassengers(
					departure.getDepartureId());
			long checkinCount = em.createQuery(
					"SELECT COUNT(s) FROM StopCheckin s "
					+ "WHERE s.departureId = :departureId",
					Long.class)
					.setParameter("departureId",
							departure.getDepartureId())
					.getSingleResult();
			long delayCount = em.createQuery(
					"SELECT COUNT(s) FROM StopCheckin s "
					+ "WHERE s.departureId = :departureId "
					+ "AND s.delayMinutes > 0",
					Long.class)
					.setParameter("departureId",
							departure.getDepartureId())
					.getSingleResult();
			BigDecimal rating = averageGuideRating(
					departure.getDepartureId(), guideId);
			result.add(new GuideQueryView.HistoryRow(
					departure, name, passengerCount,
					checkinCount, delayCount, rating));
	 }
	 return result;
	}

	@Override
	public GuideQueryView.HistoryDetail getHistoryDetail(
			Integer guideId, Integer departureId) {
		requireGuide(guideId);
		TripAssignment assignment = em.find(
				TripAssignment.class,
				tripAssignmentKey(departureId, guideId));
		check(assignment != null
				&& IConstants.DUTY_GUIDE.equals(assignment.getDuty()),
				"Không tìm thấy chuyến hoặc bạn không được phân công "
				+ "chuyến này.");
		Departure departure = em.find(Departure.class, departureId);
		check(departure != null
				&& IConstants.DEPARTURE_FINISHED.equals(departure.getStatus()),
				"Không tìm thấy chuyến hoặc bạn không được phân công "
				+ "chuyến này.");
		GuideQueryView.HistoryRow row = findMyHistory(
				guideId, null, null, null).stream()
				.filter(item -> departureId.equals(
						item.getDeparture().getDepartureId()))
				.findFirst().orElse(null);
		check(row != null,
				"Không tìm thấy chuyến hoặc bạn không được phân công "
				+ "chuyến này.");
		return new GuideQueryView.HistoryDetail(row,
				departure.getMeetingPoint());
	}

	private void requireGuide(Integer guideId) {
		UserAccount user = guideId == null ? null
				: em.find(UserAccount.class, guideId);
		check(user != null
				&& IConstants.USER_ACTIVE.equals(user.getStatus())
				&& IConstants.ROLE_GUIDE.equals(user.getRoleName()),
				"Bạn không có quyền xem dữ liệu này.");
	}

	private com.antravel.entity.TripAssignmentPK tripAssignmentKey(
			Integer departureId, Integer guideId) {
		com.antravel.entity.TripAssignmentPK key =
				new com.antravel.entity.TripAssignmentPK();
		key.setDepartureId(departureId);
		key.setUserId(guideId);
		return key;
	}

	private CashEntry findCommissionEntry(Integer departureId,
			Integer guideId, String status) {
		return em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.departureId = :departureId "
				+ "AND c.payeeId = :guideId "
				+ "AND c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.status = :status "
				+ "ORDER BY c.entryAt DESC",
				CashEntry.class)
				.setParameter("departureId", departureId)
				.setParameter("guideId", guideId)
				.setParameter("direction", IConstants.CASH_OUT)
				.setParameter("entryType", IConstants.ENTRY_COMMISSION)
				.setParameter("status", status)
				.setMaxResults(1)
				.getResultList()
				.stream().findFirst().orElse(null);
	}

	private String findTourName(Departure departure) {
		Tour tour = departure == null || departure.getTourId() == null
				? null : em.find(Tour.class, departure.getTourId());
		return tour == null
				? "Chuyến #" + departure.getDepartureId()
				: tour.getTourName();
	}

	private long countPassengers(Integer departureId) {
		Long count = em.createQuery(
				"SELECT COALESCE(SUM(b.adultCount + b.childCount),0) "
				+ "FROM Booking b "
				+ "WHERE b.departureId = :departureId "
				+ "AND b.status = :confirmed",
				Long.class)
				.setParameter("departureId", departureId)
				.setParameter("confirmed", IConstants.BOOKING_CONFIRMED)
				.getSingleResult();
		return count == null ? 0 : count;
	}

	private BigDecimal averageGuideRating(Integer departureId,
			Integer guideId) {
		List<Booking> bookings = em.createQuery(
				"SELECT b FROM Booking b "
				+ "WHERE b.departureId = :departureId "
				+ "AND b.status = :confirmed",
				Booking.class)
				.setParameter("departureId", departureId)
				.setParameter("confirmed", IConstants.BOOKING_CONFIRMED)
				.getResultList();
		BigDecimal sum = BigDecimal.ZERO;
		int count = 0;
		for (Booking booking : bookings) {
			TourReview review = reviewService.findByBookingId(
					booking.getBookingId());
			if (review != null
					&& guideId.equals(review.getGuideId())
					&& IConstants.REVIEW_VISIBLE.equals(review.getStatus())
					&& review.getGuideRating() != null) {
				sum = sum.add(BigDecimal.valueOf(
						review.getGuideRating()));
				count++;
		 }
	 }
	 return count == 0 ? BigDecimal.ZERO
				: sum.divide(BigDecimal.valueOf(count), 1,
						RoundingMode.HALF_UP);
	}
}
