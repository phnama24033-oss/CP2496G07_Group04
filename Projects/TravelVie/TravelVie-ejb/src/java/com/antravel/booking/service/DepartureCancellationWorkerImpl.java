package com.antravel.booking.service;

import com.antravel.common.AbstractService;
import com.antravel.common.IConstants;
import com.antravel.document.service.DocumentService;
import com.antravel.entity.AuditLog;
import com.antravel.entity.Booking;
import com.antravel.entity.CashEntry;
import com.antravel.entity.Departure;
import com.antravel.entity.Notification;
import com.antravel.entity.Tour;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.annotation.Resource;
import jakarta.ejb.SessionContext;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Stateless
public class DepartureCancellationWorkerImpl extends AbstractService
		implements DepartureCancellationWorker {

	@Resource
	private SessionContext sessionContext;

	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");

	@EJB
	private DocumentService documentService;

	@Override
	@TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
	public DepartureOutcomeResult cancelBooking(Integer bookingId,
			Integer departureId, Integer actorId, String reason) {
		if (bookingId == null || departureId == null) {
			return new DepartureOutcomeResult(
					DepartureOutcome.ERROR, BigDecimal.ZERO,
					"Đơn hoặc chuyến không hợp lệ.");
		}
		try {
			Booking booking = em.find(Booking.class, bookingId,
					LockModeType.PESSIMISTIC_WRITE);
			if (booking == null) {
				return new DepartureOutcomeResult(
						DepartureOutcome.SKIPPED, BigDecimal.ZERO,
						"Không tìm thấy đơn.");
			}
			if (!java.util.Objects.equals(departureId,
					booking.getDepartureId())) {
				return new DepartureOutcomeResult(
						DepartureOutcome.SKIPPED, BigDecimal.ZERO,
						"Đơn không thuộc chuyến.");
			}
			if (!IConstants.BOOKING_HOLDING.equals(booking.getStatus())
					&& !IConstants.BOOKING_PENDING.equals(booking.getStatus())
					&& !IConstants.BOOKING_CONFIRMED.equals(booking.getStatus())) {
				return new DepartureOutcomeResult(
						DepartureOutcome.SKIPPED, BigDecimal.ZERO,
						"Đơn đã được xử lý.");
			}

			Departure departure = em.find(Departure.class, departureId,
					LockModeType.PESSIMISTIC_WRITE);
			check(departure != null,
					"Không tìm thấy chuyến khởi hành.");
			check(IConstants.DEPARTURE_CANCELLED.equals(departure.getStatus()),
					"Chuyến chưa bị hủy nên không thể hủy hàng loạt đơn.");

			String oldStatus = booking.getStatus();
			String statusNote = "Chuyến bị hủy: "
					+ (reason == null ? "" : reason.trim());
			LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
			int changed = em.createQuery(
					"UPDATE Booking b SET b.status = :cancelled, "
					+ "b.statusNote = :statusNote, b.cancelledAt = :cancelledAt "
					+ "WHERE b.bookingId = :bookingId "
					+ "AND b.status = :oldStatus")
					.setParameter("cancelled", IConstants.BOOKING_CANCELLED)
					.setParameter("statusNote", statusNote)
					.setParameter("cancelledAt", now)
					.setParameter("bookingId", bookingId)
					.setParameter("oldStatus", oldStatus)
					.executeUpdate();
			if (changed != 1) {
				return new DepartureOutcomeResult(
						DepartureOutcome.SKIPPED, BigDecimal.ZERO,
						"Dữ liệu vừa được người khác thay đổi.");
			}
			booking.setStatus(IConstants.BOOKING_CANCELLED);
			booking.setStatusNote(statusNote);
			booking.setCancelledAt(now);

			documentService.cancelDocumentsForBooking(
					bookingId, actorId, reason);

			BigDecimal netPaid = calculatePaidNet(bookingId);
			if (netPaid.signum() > 0) {
				List<CashEntry> existing = em.createQuery(
						"SELECT c FROM CashEntry c "
						+ "WHERE c.bookingId = :bookingId "
						+ "AND c.direction = :direction "
						+ "AND c.entryType = :entryType "
						+ "AND c.status = :status "
						+ "AND c.note = :note",
						CashEntry.class)
						.setParameter("bookingId", bookingId)
						.setParameter("direction", IConstants.CASH_OUT)
						.setParameter("entryType", IConstants.ENTRY_REFUND)
						.setParameter("status", IConstants.CASH_STATUS_PENDING)
						.setParameter("note", "Chuyến bị hủy")
						.setMaxResults(1).getResultList();
				if (existing.isEmpty()) {
					CashEntry refund = new CashEntry();
					refund.setDirection(IConstants.CASH_OUT);
					refund.setEntryType(IConstants.ENTRY_REFUND);
					refund.setStatus(IConstants.CASH_STATUS_PENDING);
					refund.setAmount(netPaid.setScale(0,
							RoundingMode.HALF_UP));
					refund.setTaxRate(BigDecimal.ZERO);
					refund.setPayMethod("BANK_TRANSFER");
					refund.setReferenceCode("TV-RF-CANCEL-" + bookingId
							+ "-" + UUID.randomUUID().toString()
									.substring(0, 8).toUpperCase());
					refund.setBookingId(bookingId);
					refund.setDepartureId(departureId);
					refund.setCreatedBy(actorId);
					refund.setNote("Chuyến bị hủy");
					refund.setEntryAt(now);
					em.persist(refund);
				}
			}

			Tour tour = em.find(Tour.class, departure.getTourId());
			if (booking.getCustomerId() != null) {
				Notification notification = new Notification();
				notification.setDepartureId(departureId);
				notification.setUserId(booking.getCustomerId());
				notification.setSenderId(actorId);
				notification.setNoticeType(IConstants.NOTICE_BOOKING_INFO);
				notification.setTitle("Chuyến khởi hành đã bị hủy");
				notification.setContent("Chuyến "
						+ (tour == null ? "" : tour.getTourName())
						+ " ngày "
						+ (departure.getStartAt() == null ? ""
								: departure.getStartAt().format(
										DateTimeFormatter.ofPattern(
												"dd/MM/yyyy")))
						+ " đã bị hủy. Đơn #" + bookingId
						+ " được hủy và hoàn 100% số tiền đã thanh toán."
						+ (reason == null || reason.trim().isEmpty() ? ""
								: " Lý do: " + reason.trim()));
				notification.setCreatedAt(now);
				em.persist(notification);
			}

			AuditLog audit = new AuditLog();
			audit.setUserId(actorId);
			audit.setModuleName("BOOKING");
			audit.setActionName(IConstants.ACTION_UPDATE);
			audit.setRecordId(String.valueOf(bookingId));
			audit.setOldData("{\"status\":\"" + oldStatus + "\"}");
			audit.setNewData("{\"status\":\"CANCELLED\",\"statusNote\":\""
					+ jsonEscape(statusNote) + "\",\"refundAmount\":\""
					+ netPaid.toPlainString() + "\"}");
			audit.setCreatedAt(now);
			em.persist(audit);
			em.flush();
			return new DepartureOutcomeResult(
					DepartureOutcome.CANCELLED, netPaid, null);
		} catch (RuntimeException e) {
			if (sessionContext != null) {
				sessionContext.setRollbackOnly();
			}
			String message = e.getMessage() == null
					? "Lỗi hệ thống khi hủy đơn."
					: e.getMessage();
			return new DepartureOutcomeResult(
					DepartureOutcome.ERROR, BigDecimal.ZERO, message);
		}
	}

	private BigDecimal calculatePaidNet(Integer bookingId) {
		BigDecimal paid = sumCash(bookingId, IConstants.CASH_IN,
				IConstants.ENTRY_BOOKING);
		BigDecimal refunded = sumCash(bookingId, IConstants.CASH_OUT,
				IConstants.ENTRY_REFUND);
		return paid.subtract(refunded).max(BigDecimal.ZERO)
				.setScale(0, RoundingMode.HALF_UP);
	}

	private BigDecimal sumCash(Integer bookingId, String direction,
			String entryType) {
		@SuppressWarnings("unchecked")
		List<Number> rows = em.createNativeQuery(
				"SELECT COALESCE(SUM(amount), 0) FROM CashEntry "
				+ "WHERE bookingId = ? "
				+ "AND direction = ? "
				+ "AND entryType = ? "
				+ "AND status = ?")
				.setParameter(1, bookingId)
				.setParameter(2, direction)
				.setParameter(3, entryType)
				.setParameter(4, IConstants.CASH_STATUS_PAID)
				.getResultList();
		if (rows.isEmpty() || rows.get(0) == null) {
			return BigDecimal.ZERO;
		}
		Object value = rows.get(0);
		if (value instanceof BigDecimal) {
			return (BigDecimal) value;
		}
		return new BigDecimal(value.toString())
				.setScale(0, RoundingMode.HALF_UP);
	}

	private String jsonEscape(String value) {
		if (value == null) {
			return "";
		}
		return value.replace("\\", "\\\\").replace("\"", "\\\"")
				.replace("\r", "\\r").replace("\n", "\\n");
	}
}
