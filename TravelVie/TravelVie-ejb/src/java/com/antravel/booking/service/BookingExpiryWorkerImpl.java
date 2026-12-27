package com.antravel.booking.service;

import com.antravel.common.AbstractService;
import com.antravel.common.BusinessRules;
import com.antravel.common.IConstants;
import com.antravel.entity.AuditLog;
import com.antravel.entity.Booking;
import com.antravel.entity.CashEntry;
import com.antravel.entity.Notification;
import com.antravel.entity.UserAccount;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;

/**
 * Xử lý một đơn trong mỗi transaction độc lập.
 */
@Stateless
public class BookingExpiryWorkerImpl extends AbstractService
		implements BookingExpiryWorker {

	private static final String EXPIRED_NOTICE =
			"Đơn #%d đã hết hạn giữ chỗ vì chưa thanh toán.";
	private static final String REMINDER_NOTICE =
			"Đơn #%d sắp hết hạn giữ chỗ. Vui lòng hoàn tất thanh toán.";

	@Override
	@TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
	public ExpiryOutcome expireHolding(Integer bookingId, LocalDateTime now,
			Integer systemUserId) {
		requireSystemAccount(systemUserId);
		Booking booking = bookingId == null ? null
				: em.find(Booking.class, bookingId,
						LockModeType.PESSIMISTIC_WRITE);
		if (!isOverdueHolding(booking, now)) {
			return ExpiryOutcome.SKIPPED;
		}

		boolean pendingOnlinePayment = hasPendingOnlinePayment(bookingId);
		if (pendingOnlinePayment
				&& now.isBefore(booking.getHoldUntil().plusMinutes(
						BusinessRules.PENDING_GRACE_MINUTES))) {
			return ExpiryOutcome.SKIPPED_PENDING;
		}

		String oldStatusNote = booking.getStatusNote();
		int updated = em.createQuery(
				"UPDATE Booking b SET b.status = :expired, "
				+ "b.statusNote = :statusNote "
				+ "WHERE b.bookingId = :bookingId "
				+ "AND b.status = :holding AND b.holdUntil < :now")
				.setParameter("expired", IConstants.BOOKING_EXPIRED)
				.setParameter("statusNote", "Hết hạn giữ chỗ")
				.setParameter("bookingId", bookingId)
				.setParameter("holding", IConstants.BOOKING_HOLDING)
				.setParameter("now", now)
				.executeUpdate();
		if (updated != 1) {
			return ExpiryOutcome.SKIPPED;
		}

		writeAudit(systemUserId, IConstants.ACTION_UPDATE,
				String.valueOf(bookingId),
				"{\"status\":\"HOLDING\",\"statusNote\":"
				+ jsonString(oldStatusNote) + ",\"holdUntil\":\""
				+ booking.getHoldUntil() + "\"}",
				"{\"status\":\"EXPIRED\","
				+ "\"statusNote\":\"Hết hạn giữ chỗ\"}", now);

		UserAccount customer = booking.getCustomerId() == null ? null
				: em.find(UserAccount.class, booking.getCustomerId());
		if (customer != null) {
			String content = String.format(EXPIRED_NOTICE, bookingId);
			createNotificationIfMissing(booking, customer.getUserId(),
					systemUserId, BusinessRules.NOTICE_BOOKING_EXPIRED,
					"Giữ chỗ đã hết hạn", content, now);
		}
		return ExpiryOutcome.EXPIRED;
	}

	@Override
	@TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
	public boolean sendExpiryReminder(Integer bookingId, LocalDateTime now,
			Integer systemUserId) {
		requireSystemAccount(systemUserId);
		Booking booking = bookingId == null ? null
				: em.find(Booking.class, bookingId,
						LockModeType.PESSIMISTIC_WRITE);
		if (booking == null
				|| !IConstants.BOOKING_HOLDING.equals(booking.getStatus())
				|| booking.getHoldUntil() == null
				|| !booking.getHoldUntil().isAfter(now)
				|| !booking.getHoldUntil().isBefore(now.plusHours(
						BusinessRules.BOOKING_EXPIRY_REMINDER_HOURS))) {
			return false;
		}
		UserAccount customer = booking.getCustomerId() == null ? null
				: em.find(UserAccount.class, booking.getCustomerId());
		if (customer == null) {
			return false;
		}

		String content = String.format(REMINDER_NOTICE, bookingId);
		return createNotificationIfMissing(booking, customer.getUserId(),
				systemUserId, BusinessRules.NOTICE_BOOKING_EXPIRY_REMINDER,
				"Sắp hết hạn giữ chỗ", content, now);
	}

	private boolean isOverdueHolding(Booking booking, LocalDateTime now) {
		return booking != null
				&& IConstants.BOOKING_HOLDING.equals(booking.getStatus())
				&& booking.getHoldUntil() != null
				&& booking.getHoldUntil().isBefore(now);
	}

	private boolean hasPendingOnlinePayment(Integer bookingId) {
		Long count = em.createQuery(
				"SELECT COUNT(c) FROM CashEntry c "
				+ "WHERE c.bookingId = :bookingId "
				+ "AND c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.status = :status "
				+ "AND c.payMethod IN (:card, :wallet)", Long.class)
				.setParameter("bookingId", bookingId)
				.setParameter("direction", IConstants.CASH_IN)
				.setParameter("entryType", IConstants.ENTRY_BOOKING)
				.setParameter("status", IConstants.CASH_STATUS_PENDING)
				.setParameter("card", "CARD")
				.setParameter("wallet", "EWALLET")
				.getSingleResult();
		return count != null && count > 0;
	}

	private boolean createNotificationIfMissing(Booking booking,
			Integer customerId, Integer systemUserId, String noticeType,
			String title, String content, LocalDateTime createdAt) {
		Long count = em.createQuery(
				"SELECT COUNT(n) FROM Notification n "
				+ "WHERE n.userId = :userId AND n.noticeType = :noticeType "
				+ "AND n.content = :content", Long.class)
				.setParameter("userId", customerId)
				.setParameter("noticeType", noticeType)
				.setParameter("content", content)
				.getSingleResult();
		if (count != null && count > 0) {
			return false;
		}

		Notification notification = new Notification();
		notification.setDepartureId(booking.getDepartureId());
		notification.setUserId(customerId);
		notification.setSenderId(systemUserId);
		notification.setNoticeType(noticeType);
		notification.setTitle(title);
		notification.setContent(content);
		notification.setCreatedAt(createdAt);
		em.persist(notification);
		em.flush();
		writeAudit(systemUserId, IConstants.ACTION_INSERT,
				String.valueOf(notification.getNotificationId()), "{}",
				"{\"module\":\"BOOKING\",\"noticeType\":\""
				+ jsonEscape(noticeType) + "\",\"bookingId\":"
				+ booking.getBookingId() + "}", createdAt);
		return true;
	}

	private void requireSystemAccount(Integer systemUserId) {
		check(systemUserId != null
				&& em.find(UserAccount.class, systemUserId) != null,
				"Hệ thống chưa cấu hình tài khoản xử lý giao dịch.");
	}

	private void writeAudit(Integer systemUserId, String actionName,
			String recordId, String oldData, String newData,
			LocalDateTime createdAt) {
		AuditLog audit = new AuditLog();
		audit.setUserId(systemUserId);
		audit.setModuleName("BOOKING");
		audit.setActionName(actionName);
		audit.setRecordId(recordId);
		audit.setOldData(oldData);
		audit.setNewData(newData);
		audit.setCreatedAt(createdAt);
		em.persist(audit);
	}

	private String jsonString(String value) {
		return value == null ? "null" : "\"" + jsonEscape(value) + "\"";
	}

	private String jsonEscape(String value) {
		if (value == null) {
			return "";
		}
		StringBuilder escaped = new StringBuilder(value.length());
		for (int index = 0; index < value.length(); index++) {
			char character = value.charAt(index);
			switch (character) {
				case '"':
					escaped.append("\\\"");
					break;
				case '\\':
					escaped.append("\\\\");
					break;
				case '\b':
					escaped.append("\\b");
					break;
				case '\f':
					escaped.append("\\f");
					break;
				case '\n':
					escaped.append("\\n");
					break;
				case '\r':
					escaped.append("\\r");
					break;
				case '\t':
					escaped.append("\\t");
					break;
				default:
					if (character < 0x20) {
						escaped.append("\\u");
						String hex = Integer.toHexString(character);
						for (int padding = hex.length(); padding < 4;
								padding++) {
							escaped.append('0');
						}
						escaped.append(hex);
					} else {
						escaped.append(character);
					}
			}
		}
		return escaped.toString();
	}
}
