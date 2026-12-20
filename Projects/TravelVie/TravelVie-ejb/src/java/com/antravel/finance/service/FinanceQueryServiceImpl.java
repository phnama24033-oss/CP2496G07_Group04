package com.antravel.finance.service;

import com.antravel.common.AbstractService;
import com.antravel.common.IConstants;
import com.antravel.entity.Booking;
import com.antravel.entity.BookingDocument;
import com.antravel.entity.CashEntry;
import com.antravel.entity.Departure;
import com.antravel.entity.Tour;
import com.antravel.entity.UserAccount;
import jakarta.ejb.Stateless;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Stateless
public class FinanceQueryServiceImpl extends AbstractService
		implements FinanceQueryService {

	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");

	@Override
	public List<FinancePaymentView.BookingPaymentRow> findBookingPayments(
			Integer userId, String bookingStatus, String paymentStatus,
			String reconciliationStatus, LocalDate fromDate, LocalDate toDate,
			Integer tourId, String searchText, int first, int pageSize,
			String sortField, boolean ascending) {
		requireAccountantOrAdmin(userId);
		checkDateRange(fromDate, toDate);
		List<Booking> bookings = queryBookings(bookingStatus, fromDate,
				toDate, tourId, searchText);
		List<FinancePaymentView.BookingPaymentRow> all = buildRows(bookings);
		all.removeIf(row -> paymentStatus != null
				&& !paymentStatus.isBlank()
				&& !paymentStatus.equals(row.getPaymentStatus()));
		all.removeIf(row -> reconciliationStatus != null
				&& !reconciliationStatus.isBlank()
				&& !reconciliationStatus.equals(row.getReconciliationStatus()));
		all.sort((left, right) -> compareRows(left, right, sortField,
				ascending));
		int end = Math.min(all.size(), first + pageSize);
		return first >= all.size() ? List.of()
				: new ArrayList<>(all.subList(first, end));
	}

	@Override
	public long countBookingPayments(Integer userId, String bookingStatus,
			String paymentStatus, String reconciliationStatus,
			LocalDate fromDate, LocalDate toDate, Integer tourId,
			String searchText) {
		requireAccountantOrAdmin(userId);
		checkDateRange(fromDate, toDate);
		List<Booking> bookings = queryBookings(bookingStatus, fromDate,
				toDate, tourId, searchText);
		long count = 0;
		for (Booking booking : bookings) {
			FinancePaymentView.BookingPaymentRow row =
					buildRow(booking);
			if (paymentStatus != null && !paymentStatus.isBlank()
					&& !paymentStatus.equals(row.getPaymentStatus())) {
				continue;
			}
			if (reconciliationStatus != null
					&& !reconciliationStatus.isBlank()
					&& !reconciliationStatus.equals(
							row.getReconciliationStatus())) {
				continue;
			}
			count++;
		}
		return count;
	}

	@Override
	public FinancePaymentView.PaymentTotals findBookingPaymentTotals(
			Integer userId, String bookingStatus, String paymentStatus,
			String reconciliationStatus, LocalDate fromDate, LocalDate toDate,
			Integer tourId, String searchText) {
		requireAccountantOrAdmin(userId);
		checkDateRange(fromDate, toDate);
		List<Booking> bookings = queryBookings(bookingStatus, fromDate,
				toDate, tourId, searchText);
		BigDecimal total = BigDecimal.ZERO;
		BigDecimal paid = BigDecimal.ZERO;
		BigDecimal missing = BigDecimal.ZERO;
		for (Booking booking : bookings) {
			FinancePaymentView.BookingPaymentRow row = buildRow(booking);
			if (paymentStatus != null && !paymentStatus.isBlank()
					&& !paymentStatus.equals(row.getPaymentStatus())) {
				continue;
			}
			if (reconciliationStatus != null
					&& !reconciliationStatus.isBlank()
					&& !reconciliationStatus.equals(
							row.getReconciliationStatus())) {
				continue;
			}
			total = total.add(booking.getTotalAmount() == null
					? BigDecimal.ZERO : booking.getTotalAmount());
			paid = paid.add(row.getPaidAmount());
			missing = missing.add(row.getMissingAmount());
		}
		return new FinancePaymentView.PaymentTotals(
				total.setScale(0, RoundingMode.HALF_UP),
				paid.setScale(0, RoundingMode.HALF_UP),
				missing.setScale(0, RoundingMode.HALF_UP));
	}

	@Override
	public Map<String, Long> countBookingPaymentChips(Integer userId) {
		requireAccountantOrAdmin(userId);
		List<Booking> bookings = em.createQuery(
				"SELECT b FROM Booking b",
				Booking.class).getResultList();
		long unreconciled = 0;
		long pending = 0;
		for (Booking booking : bookings) {
			FinancePaymentView.BookingPaymentRow row =
					buildRow(booking);
			if ("Chưa đối chiếu".equals(
					row.getReconciliationStatus())) {
				unreconciled++;
			}
			if ("Chờ xác nhận".equals(row.getPaymentStatus())) {
				pending++;
			}
		}
		Map<String, Long> result = new LinkedHashMap<>();
		result.put("unreconciled", unreconciled);
		result.put("pending", pending);
		return result;
	}

	@Override
	public Map<Integer, String> findTourOptions(Integer userId) {
		requireAccountantOrAdmin(userId);
		List<Tour> tours = em.createQuery(
				"SELECT t FROM Tour t ORDER BY t.tourName",
				Tour.class).getResultList();
		Map<Integer, String> options = new LinkedHashMap<>();
		for (Tour tour : tours) {
			options.put(tour.getTourId(), tour.getTourName());
		}
		return options;
	}

	@Override
	public FinancePaymentView.BookingPaymentDetail getBookingPaymentDetail(
			Integer bookingId, Integer userId) {
		requireAccountantOrAdmin(userId);
		Booking booking = bookingId == null ? null
				: em.find(Booking.class, bookingId);
		check(booking != null,
				"Không tìm thấy đơn đặt tour. Có thể dữ liệu đã bị xóa.");
		Departure departure = em.find(Departure.class,
				booking.getDepartureId());
		Tour tour = departure == null ? null
				: em.find(Tour.class, departure.getTourId());
		List<CashEntry> entries = em.createQuery(
				"SELECT c FROM CashEntry c WHERE c.bookingId = :bookingId "
				+ "ORDER BY c.entryAt ASC, c.entryId ASC",
				CashEntry.class)
				.setParameter("bookingId", bookingId)
				.getResultList();
		List<BookingDocument> documents = em.createQuery(
				"SELECT d FROM BookingDocument d "
				+ "WHERE d.bookingId = :bookingId "
				+ "ORDER BY d.issuedAt DESC, d.documentId DESC",
				BookingDocument.class)
				.setParameter("bookingId", bookingId)
				.getResultList();
		return new FinancePaymentView.BookingPaymentDetail(
				booking, tour == null ? "" : tour.getTourName(),
				departure == null ? null : departure.getStartAt(),
				departure == null ? null : departure.getEndAt(),
				entries, documents);
	}

	@Override
	public byte[] exportBookingPayments(Integer userId,
			String bookingStatus, String paymentStatus,
			String reconciliationStatus, LocalDate fromDate, LocalDate toDate,
			Integer tourId, String searchText) {
		requireAccountantOrAdmin(userId);
		checkDateRange(fromDate, toDate);
		List<Booking> bookings = queryBookings(bookingStatus, fromDate,
				toDate, tourId, searchText);
		StringBuilder csv = new StringBuilder(
				"Mã đơn,Khách hàng,Điện thoại,Chuyến đi,Ngày khởi hành,"
				+ "Tổng tiền,Đã thu,Còn thiếu,Trạng thái đơn,"
				+ "Trạng thái thanh toán,Đối chiếu\r\n");
		int exportedCount = 0;
		for (Booking booking : bookings) {
			FinancePaymentView.BookingPaymentRow row = buildRow(booking);
			if (paymentStatus != null && !paymentStatus.isBlank()
					&& !paymentStatus.equals(row.getPaymentStatus())) {
				continue;
			}
			if (reconciliationStatus != null
					&& !reconciliationStatus.isBlank()
					&& !reconciliationStatus.equals(
							row.getReconciliationStatus())) {
				continue;
			}
			csv.append(csvField(String.valueOf(booking.getBookingId())))
					.append(',').append(csvField(booking.getContactName()))
					.append(',').append(csvField(booking.getContactPhone()))
					.append(',').append(csvField(row.getTourName()))
					.append(',').append(csvField(row.getStartAt() == null ? ""
							: row.getStartAt().toLocalDate().toString()))
					.append(',').append(csvField(
							money(booking.getTotalAmount())))
					.append(',').append(csvField(
							money(row.getPaidAmount())))
					.append(',').append(csvField(
							money(row.getMissingAmount())))
					.append(',').append(csvField(booking.getStatus()))
					.append(',').append(csvField(row.getPaymentStatus()))
					.append(',').append(csvField(row.getReconciliationStatus()))
					.append("\r\n");
			exportedCount++;
		}
		if (exportedCount == 0) {
			throw new com.antravel.common.BusinessException(
					"Không có dữ liệu để xuất.");
		}
		return csv.toString().getBytes(StandardCharsets.UTF_8);
	}

	private void checkDateRange(LocalDate fromDate, LocalDate toDate) {
		check(fromDate == null || toDate == null
				|| !fromDate.isAfter(toDate),
				"Khoảng ngày không hợp lệ: ngày bắt đầu phải trước ngày kết thúc.");
	}

	private void requireAccountantOrAdmin(Integer userId) {
		UserAccount user = userId == null
				? null : em.find(UserAccount.class, userId);
		check(user != null && IConstants.USER_ACTIVE.equals(user.getStatus())
				&& (IConstants.ROLE_ACCOUNTANT.equals(user.getRoleName())
				|| IConstants.ROLE_ADMIN.equals(user.getRoleName())),
				"Bạn không có quyền thực hiện thao tác này.");
	}

	private List<Booking> queryBookings(String bookingStatus,
			LocalDate fromDate, LocalDate toDate, Integer tourId,
			String searchText) {
		StringBuilder jpql = new StringBuilder(
				"SELECT b FROM Booking b WHERE 1=1");
		if (bookingStatus != null && !bookingStatus.isBlank()) {
			jpql.append(" AND b.status = :bookingStatus");
		}
		if (fromDate != null) {
			jpql.append(" AND b.createdAt >= :fromDate");
		}
		if (toDate != null) {
			jpql.append(" AND b.createdAt < :toDateExclusive");
		}
		if (tourId != null) {
			jpql.append(" AND EXISTS (SELECT d FROM Departure d "
					+ "WHERE d.departureId = b.departureId "
					+ "AND d.tourId = :tourId)");
		}
		jpql.append(" ORDER BY b.createdAt DESC, b.bookingId DESC");
		jakarta.persistence.TypedQuery<Booking> query =
				em.createQuery(jpql.toString(), Booking.class);
		if (bookingStatus != null && !bookingStatus.isBlank()) {
			query.setParameter("bookingStatus", bookingStatus);
		}
		if (fromDate != null) {
			query.setParameter("fromDate", fromDate.atStartOfDay());
		}
		if (toDate != null) {
			query.setParameter("toDateExclusive",
					toDate.plusDays(1).atStartOfDay());
		}
		if (tourId != null) {
			query.setParameter("tourId", tourId);
		}
		List<Booking> bookings = query.getResultList();
		if (searchText == null || searchText.trim().isEmpty()) {
			return bookings;
		}
		String keyword = searchText.trim().toLowerCase(Locale.ROOT);
		List<Booking> matched = new ArrayList<>();
		for (Booking booking : bookings) {
			String name = booking.getContactName() == null ? ""
					: booking.getContactName().toLowerCase(Locale.ROOT);
			String phone = booking.getContactPhone() == null ? ""
					: booking.getContactPhone();
			String id = String.valueOf(booking.getBookingId());
			Departure departure = em.find(Departure.class,
					booking.getDepartureId());
			Tour tour = departure == null ? null
					: em.find(Tour.class, departure.getTourId());
			String tourName = tour == null || tour.getTourName() == null
					? "" : tour.getTourName().toLowerCase(Locale.ROOT);
			if (id.contains(keyword) || name.contains(keyword)
					|| phone.contains(keyword)
					|| tourName.contains(keyword)) {
				matched.add(booking);
			}
		}
		return matched;
	}

	private List<FinancePaymentView.BookingPaymentRow> buildRows(
			List<Booking> bookings) {
		List<FinancePaymentView.BookingPaymentRow> result = new ArrayList<>();
		for (Booking booking : bookings) {
			result.add(buildRow(booking));
		}
		return result;
	}

	private FinancePaymentView.BookingPaymentRow buildRow(Booking booking) {
		Departure departure = em.find(Departure.class,
				booking.getDepartureId());
		Tour tour = departure == null ? null
				: em.find(Tour.class, departure.getTourId());
		List<CashEntry> entries = em.createQuery(
				"SELECT c FROM CashEntry c WHERE c.bookingId = :bookingId "
				+ "ORDER BY c.entryAt DESC, c.entryId DESC",
				CashEntry.class)
				.setParameter("bookingId", booking.getBookingId())
				.getResultList();
		BigDecimal paidIn = BigDecimal.ZERO;
		BigDecimal paidOut = BigDecimal.ZERO;
		boolean hasPending = false;
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		LocalDateTime warningFrom = now.minusDays(
				com.antravel.common.BusinessRules.UNRECONCILED_WARN_DAYS);
		for (CashEntry entry : entries) {
			if (IConstants.CASH_STATUS_PENDING.equals(entry.getStatus())) {
				if (IConstants.ENTRY_BOOKING.equals(entry.getEntryType())) {
					hasPending = true;
				}
			}
			if (IConstants.CASH_STATUS_PAID.equals(entry.getStatus())
					&& IConstants.CASH_IN.equals(entry.getDirection())
					&& IConstants.ENTRY_BOOKING.equals(entry.getEntryType())
					&& entry.getAmount() != null) {
				paidIn = paidIn.add(entry.getAmount());
			}
			if (IConstants.CASH_STATUS_PAID.equals(entry.getStatus())
					&& IConstants.CASH_OUT.equals(entry.getDirection())
					&& IConstants.ENTRY_REFUND.equals(entry.getEntryType())
					&& entry.getAmount() != null) {
				paidOut = paidOut.add(entry.getAmount());
			}
		}
		BigDecimal viewPaid = readPaidAmountFromView(booking.getBookingId());
		BigDecimal paidNet = (viewPaid == null
				? paidIn.subtract(paidOut) : viewPaid)
				.setScale(0, RoundingMode.HALF_UP);
		BigDecimal total = booking.getTotalAmount() == null
				? BigDecimal.ZERO : booking.getTotalAmount();
		BigDecimal missing = total.subtract(paidNet)
				.max(BigDecimal.ZERO).setScale(0, RoundingMode.HALF_UP);
		String paymentStatus;
		if (paidOut.compareTo(BigDecimal.ZERO) > 0
				&& paidNet.compareTo(BigDecimal.ZERO) <= 0) {
			paymentStatus = "Đã hoàn";
		} else if (paidOut.compareTo(BigDecimal.ZERO) > 0
				&& paidNet.compareTo(total) < 0) {
			paymentStatus = "Hoàn một phần";
		} else if (hasPending) {
			paymentStatus = "Chờ xác nhận";
		} else if (paidNet.compareTo(BigDecimal.ZERO) <= 0) {
			paymentStatus = "Chưa thanh toán";
		} else if (paidNet.compareTo(total) >= 0) {
			paymentStatus = "Đã thanh toán đủ";
		} else {
			paymentStatus = "Hoàn một phần";
		}

		boolean hasUnreconciled = false;
		for (CashEntry entry : entries) {
			if (IConstants.CASH_STATUS_PAID.equals(entry.getStatus())
					&& IConstants.CASH_IN.equals(entry.getDirection())
					&& IConstants.ENTRY_BOOKING.equals(entry.getEntryType())
					&& entry.getReconciledAt() == null) {
				hasUnreconciled = true;
				break;
			}
		}
		String reconciliationStatus = hasUnreconciled
				? "Chưa đối chiếu" : "Đã đối chiếu";
		return new FinancePaymentView.BookingPaymentRow(
				booking, tour == null ? "" : tour.getTourName(),
				departure == null ? null : departure.getStartAt(),
				departure == null ? null : departure.getEndAt(),
				paidNet, missing, paymentStatus,
				reconciliationStatus, hasUnreconciled && entryOldEnough(entries));
	}

	private boolean entryOldEnough(List<CashEntry> entries) {
		LocalDateTime warningFrom = LocalDateTime.now(BUSINESS_ZONE)
				.minusDays(com.antravel.common.BusinessRules.UNRECONCILED_WARN_DAYS);
		for (CashEntry entry : entries) {
			if (IConstants.CASH_STATUS_PAID.equals(entry.getStatus())
					&& IConstants.CASH_IN.equals(entry.getDirection())
					&& entry.getReconciledAt() == null
					&& entry.getEntryAt() != null
					&& entry.getEntryAt().isBefore(warningFrom)) {
				return true;
			}
		}
		return false;
	}

	private BigDecimal readPaidAmountFromView(Integer bookingId) {
		try {
			@SuppressWarnings("unchecked")
			List<Number> rows = em.createNativeQuery(
					"SELECT paidAmount FROM vwBookingReport "
					+ "WHERE bookingId = ?")
					.setParameter(1, bookingId)
					.setMaxResults(1)
					.getResultList();
			if (!rows.isEmpty() && rows.get(0) != null) {
				return new BigDecimal(rows.get(0).toString())
						.setScale(0, RoundingMode.HALF_UP);
			}
		} catch (RuntimeException ignored) {
			return null;
		}
		return null;
	}

	private int compareRows(FinancePaymentView.BookingPaymentRow left,
			FinancePaymentView.BookingPaymentRow right,
			String sortField, boolean ascending) {
		int result;
		if ("bookingId".equals(sortField)) {
			result = Integer.compare(left.getBooking().getBookingId(),
					right.getBooking().getBookingId());
		} else if ("totalAmount".equals(sortField)) {
			result = left.getBooking().getTotalAmount().compareTo(
					right.getBooking().getTotalAmount());
		} else if ("paidAmount".equals(sortField)) {
			result = left.getPaidAmount().compareTo(right.getPaidAmount());
		} else if ("missingAmount".equals(sortField)) {
			result = left.getMissingAmount().compareTo(
					right.getMissingAmount());
		} else if ("bookingStatus".equals(sortField)) {
			result = left.getBooking().getStatus().compareTo(
					right.getBooking().getStatus());
		} else if ("paymentStatus".equals(sortField)) {
			result = left.getPaymentStatus().compareTo(
					right.getPaymentStatus());
		} else {
			result = left.getBooking().getCreatedAt().compareTo(
					right.getBooking().getCreatedAt());
		}
		return ascending ? result : -result;
	}

	private String money(BigDecimal amount) {
		BigDecimal value = amount == null ? BigDecimal.ZERO
				: amount.setScale(0, RoundingMode.HALF_UP);
		String digits = value.toBigInteger().abs().toString();
		StringBuilder result = new StringBuilder();
		for (int i = 0; i < digits.length(); i++) {
			if (i > 0 && (digits.length() - i) % 3 == 0) {
				result.append('.');
			}
			result.append(digits.charAt(i));
		}
		return (value.signum() < 0 ? "-" : "") + result + " ₫";
	}

	private String csvField(String value) {
		String safe = value == null ? "" : value;
		return "\"" + safe.replace("\"", "\"\"")
				.replace(",", " ").replace("\r", " ")
				.replace("\n", " ") + "\"";
	}
}
