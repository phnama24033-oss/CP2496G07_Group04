package com.antravel.finance.service;

import com.antravel.common.AbstractService;
import com.antravel.common.BusinessRules;
import com.antravel.common.IConstants;
// [BỔ SUNG CỦA LOAN - EMAIL TỰ ĐỘNG] Gọi DocumentService để gửi mẫu hoàn tiền.
import com.antravel.document.service.DocumentService;
import com.antravel.entity.AuditLog;
import com.antravel.entity.Booking;
import com.antravel.entity.CashEntry;
import com.antravel.entity.Notification;
import com.antravel.entity.UserAccount;
// [BỔ SUNG CỦA LOAN - EMAIL TỰ ĐỘNG] Injection DocumentService dưới đây.
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Stateless
public class RefundServiceImpl extends AbstractService
		implements RefundService {

	// [BỔ SUNG CỦA LOAN - EMAIL TỰ ĐỘNG] Kết nối module tài chính với DocumentService.
	@EJB
	private DocumentService documentService;

	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");

	@Override
	public List<CashEntry> findPending(Integer accountantId) {
		requireAccountant(accountantId);
		return em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.status = :status "
				+ "ORDER BY c.entryAt ASC, c.entryId ASC",
				CashEntry.class)
				.setParameter("direction", IConstants.CASH_OUT)
				.setParameter("entryType", IConstants.ENTRY_REFUND)
				.setParameter("status", IConstants.CASH_STATUS_PENDING)
				.getResultList();
	}

	@Override
	public List<CashEntry> findPaid(Integer accountantId) {
		requireAccountant(accountantId);
		return em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.status = :status "
				+ "ORDER BY c.entryAt DESC, c.entryId DESC",
				CashEntry.class)
				.setParameter("direction", IConstants.CASH_OUT)
				.setParameter("entryType", IConstants.ENTRY_REFUND)
				.setParameter("status", IConstants.CASH_STATUS_PAID)
				.getResultList();
	}

	@Override
	public RefundView.RefundDetail getDetail(Integer accountantId,
			Integer refundEntryId) {
		requireAccountant(accountantId);
		CashEntry refund = refundEntryId == null ? null
				: em.find(CashEntry.class, refundEntryId);
		check(refund != null,
				"Yêu cầu hoàn này đã được xử lý.");
		check(IConstants.CASH_OUT.equals(refund.getDirection())
				&& IConstants.ENTRY_REFUND.equals(refund.getEntryType()),
				"Yêu cầu hoàn không hợp lệ.");

		List<CashEntry> paidEntries = findPaidEntries(refund.getBookingId());
		BigDecimal totalPaid = sum(paidEntries);
		BigDecimal totalPaidRefunded = sumPaidRefunds(
				refund.getBookingId());
		BigDecimal pendingRefunds = sumPendingRefunds(
				refund.getBookingId(), refundEntryId);
		BigDecimal remaining = totalPaid.subtract(totalPaidRefunded)
				.subtract(pendingRefunds).max(BigDecimal.ZERO)
				.setScale(0, RoundingMode.HALF_UP);
		BigDecimal refundRate = totalPaid.signum() == 0
				? BigDecimal.ZERO
				: refund.getAmount().multiply(BigDecimal.valueOf(100))
						.divide(totalPaid, 2, RoundingMode.HALF_UP);
		return new RefundView.RefundDetail(
				refund, totalPaid, totalPaidRefunded, pendingRefunds,
				remaining, refundRate, paidEntries);
	}

	@Override
	public CashEntry markRefunded(Integer accountantId,
			Integer refundEntryId, String referenceCode, String payMethod,
			LocalDateTime transferredAt) {
		requireAccountant(accountantId);
		check(referenceCode != null && !referenceCode.trim().isEmpty(),
				"Vui lòng nhập mã giao dịch hoàn tiền.");
		String normalizedCode = referenceCode.trim();

		CashEntry refund = refundEntryId == null ? null
				: em.find(CashEntry.class, refundEntryId,
						LockModeType.PESSIMISTIC_WRITE);
		check(refund != null
				&& IConstants.CASH_STATUS_PENDING.equals(refund.getStatus()),
				"Yêu cầu hoàn này đã được xử lý.");

		Long used = em.createQuery(
				"SELECT COUNT(c) FROM CashEntry c "
				+ "WHERE c.referenceCode = :referenceCode "
				+ "AND c.entryId <> :entryId",
				Long.class)
				.setParameter("referenceCode", normalizedCode)
				.setParameter("entryId", refund.getEntryId())
				.getSingleResult();
		check(used == null || used == 0,
				"Mã giao dịch " + normalizedCode + " đã được sử dụng.");
		check(payMethod != null
				&& (BusinessRules.PAYMENT_METHOD_CASH.equals(payMethod)
						|| BusinessRules.PAYMENT_METHOD_BANK_TRANSFER.equals(payMethod)
						|| "CARD".equals(payMethod)
						|| "EWALLET".equals(payMethod)),
				"Phương thức hoàn tiền không hợp lệ.");
		check(transferredAt != null,
				"Vui lòng nhập thời điểm chuyển tiền.");
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		check(!transferredAt.isAfter(now),
				"Thời điểm chuyển tiền không được ở tương lai.");

		BigDecimal paidTotal = sum(findPaidEntries(refund.getBookingId()));
		BigDecimal alreadyRefunded = sumPaidRefunds(refund.getBookingId());
		BigDecimal otherPending = sumPendingRefunds(
				refund.getBookingId(), refund.getEntryId());
		BigDecimal remaining = paidTotal.subtract(alreadyRefunded)
				.subtract(otherPending).max(BigDecimal.ZERO);
		check(refund.getAmount() != null
				&& refund.getAmount().signum() > 0,
				"Số tiền hoàn phải lớn hơn 0.");
		check(refund.getAmount().compareTo(remaining) <= 0,
				"Số tiền hoàn vượt quá số đã thu của đơn (còn có thể hoàn tối đa "
				+ formatMoney(remaining) + ").");

		String oldReferenceCode = refund.getReferenceCode();
		CashEntry originalPaid = findLatestPaidEntry(refund.getBookingId());
		if (originalPaid != null) {
			refund.setTaxRate(originalPaid.getTaxRate());
		}
		int updated = em.createQuery(
				"UPDATE CashEntry c SET c.status = :paid, "
				+ "c.referenceCode = :referenceCode, "
				+ "c.payMethod = :payMethod, c.entryAt = :transferredAt "
				+ "WHERE c.entryId = :entryId "
				+ "AND c.status = :pending")
				.setParameter("paid", IConstants.CASH_STATUS_PAID)
				.setParameter("referenceCode", normalizedCode)
				.setParameter("payMethod", payMethod)
				.setParameter("transferredAt", transferredAt)
				.setParameter("entryId", refund.getEntryId())
				.setParameter("pending", IConstants.CASH_STATUS_PENDING)
				.executeUpdate();
		check(updated == 1,
				"Yêu cầu hoàn này đã được xử lý.");
		refund.setStatus(IConstants.CASH_STATUS_PAID);
		refund.setReferenceCode(normalizedCode);
		refund.setPayMethod(payMethod);
		refund.setEntryAt(transferredAt);
		refund.setReconciledAt(now);

		Booking booking = refund.getBookingId() == null ? null
				: em.find(Booking.class, refund.getBookingId());
		if (booking != null && booking.getCustomerId() != null) {
			Notification notification = new Notification();
			notification.setDepartureId(booking.getDepartureId());
			notification.setUserId(booking.getCustomerId());
			notification.setSenderId(accountantId);
			notification.setNoticeType(IConstants.NOTICE_BOOKING_INFO);
			notification.setTitle("Hoàn tiền thành công");
			notification.setContent("Đã hoàn " + formatMoney(refund.getAmount())
					+ " cho đơn #" + booking.getBookingId() + ".");
			notification.setCreatedAt(now);
			em.persist(notification);
		}
		if (booking != null) {
			// [BỔ SUNG CỦA LOAN - EMAIL TỰ ĐỘNG] Hoàn tiền:
			// Gửi mẫu hoàn tiền khi CashEntry đã chuyển sang PAID.
			// Best-effort: lỗi email được ghi log, không thay đổi trạng thái hoàn tiền đã lưu.
			documentService.trySendMail(IConstants.TEMPLATE_REFUND_MAIL,
					booking.getBookingId());
		}
		AuditLog audit = new AuditLog();
		audit.setUserId(accountantId);
		audit.setModuleName("FINANCE");
		audit.setActionName(IConstants.ACTION_UPDATE);
		audit.setRecordId(String.valueOf(refund.getEntryId()));
		audit.setOldData("{\"status\":\"PENDING\",\"referenceCode\":\""
				+ jsonEscape(oldReferenceCode) + "\"}");
		audit.setNewData("{\"status\":\"PAID\",\"referenceCode\":\""
				+ jsonEscape(normalizedCode) + "\",\"amount\":"
				+ refund.getAmount().toPlainString()
				+ ",\"transferredAt\":\"" + transferredAt + "\"}");
		audit.setCreatedAt(now);
		em.persist(audit);
		return refund;
	}

	@Override
	public CashEntry adjustAmount(Integer accountantId,
			Integer refundEntryId, BigDecimal newAmount, String reason) {
		requireAccountant(accountantId);
		check(reason != null && reason.trim().length() >= 10,
				"Vui lòng nhập lý do điều chỉnh (ít nhất 10 ký tự).");
		CashEntry refund = refundEntryId == null ? null
				: em.find(CashEntry.class, refundEntryId,
						LockModeType.PESSIMISTIC_WRITE);
		check(refund != null
				&& IConstants.CASH_STATUS_PENDING.equals(refund.getStatus()),
				"Yêu cầu hoàn này đã được xử lý.");
		check(newAmount != null && newAmount.signum() >= 0,
				"Số tiền hoàn phải lớn hơn 0.");

		if (newAmount.signum() == 0) {
			LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
			BigDecimal oldAmount = refund.getAmount();
			int updated = em.createQuery(
					"UPDATE CashEntry c SET c.status = :failed, "
					+ "c.note = :note WHERE c.entryId = :entryId "
					+ "AND c.status = :pending")
					.setParameter("failed", IConstants.CASH_STATUS_FAILED)
					.setParameter("note",
							"Hủy yêu cầu hoàn: " + reason.trim())
					.setParameter("entryId", refund.getEntryId())
					.setParameter("pending", IConstants.CASH_STATUS_PENDING)
					.executeUpdate();
			check(updated == 1,
					"Yêu cầu hoàn này đã được xử lý.");
			refund.setStatus(IConstants.CASH_STATUS_FAILED);
			refund.setAmount(BigDecimal.ZERO);
			refund.setNote("Hủy yêu cầu hoàn: " + reason.trim());
			writeAdjustmentAudit(accountantId, refund, oldAmount,
					BigDecimal.ZERO, reason.trim(), now);
			return refund;
	 }

		BigDecimal paidTotal = sum(findPaidEntries(refund.getBookingId()));
		BigDecimal alreadyRefunded = sumPaidRefunds(refund.getBookingId());
		BigDecimal otherPending = sumPendingRefunds(
				refund.getBookingId(), refund.getEntryId());
		BigDecimal remaining = paidTotal.subtract(alreadyRefunded)
				.subtract(otherPending).max(BigDecimal.ZERO);
		check(newAmount.compareTo(remaining) <= 0,
				"Số tiền hoàn vượt quá số đã thu của đơn (còn có thể hoàn tối đa "
				+ formatMoney(remaining) + ").");

		BigDecimal oldAmount = refund.getAmount();
		refund.setAmount(newAmount.setScale(0, RoundingMode.HALF_UP));
		em.flush();
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		writeAdjustmentAudit(accountantId, refund, oldAmount,
				refund.getAmount(), reason.trim(), now);
		return refund;
	}

	private void requireAccountant(Integer accountantId) {
		UserAccount user = accountantId == null
				? null : em.find(UserAccount.class, accountantId);
		check(user != null
				&& IConstants.USER_ACTIVE.equals(user.getStatus())
				&& (IConstants.ROLE_ACCOUNTANT.equals(user.getRoleName())
					|| IConstants.ROLE_ADMIN.equals(user.getRoleName())),
				"Bạn không có quyền thực hiện thao tác này.");
	}

	private List<CashEntry> findPaidEntries(Integer bookingId) {
		if (bookingId == null) {
			return new ArrayList<>();
	 }
	 return em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.bookingId = :bookingId "
				+ "AND c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.status = :status "
				+ "ORDER BY c.entryAt ASC, c.entryId ASC",
				CashEntry.class)
				.setParameter("bookingId", bookingId)
				.setParameter("direction", IConstants.CASH_IN)
				.setParameter("entryType", IConstants.ENTRY_BOOKING)
				.setParameter("status", IConstants.CASH_STATUS_PAID)
				.getResultList();
	}

	private CashEntry findLatestPaidEntry(Integer bookingId) {
		if (bookingId == null) {
			return null;
	 }
	 List<CashEntry> entries = em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.bookingId = :bookingId "
				+ "AND c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.status = :status "
				+ "ORDER BY c.entryAt DESC, c.entryId DESC",
				CashEntry.class)
				.setParameter("bookingId", bookingId)
				.setParameter("direction", IConstants.CASH_IN)
				.setParameter("entryType", IConstants.ENTRY_BOOKING)
				.setParameter("status", IConstants.CASH_STATUS_PAID)
				.setMaxResults(1)
				.getResultList();
		return entries.isEmpty() ? null : entries.get(0);
	}

	private BigDecimal sum(List<CashEntry> entries) {
		BigDecimal total = BigDecimal.ZERO;
		for (CashEntry entry : entries) {
			if (entry.getAmount() != null) {
				total = total.add(entry.getAmount());
			}
	 }
	 return total.setScale(0, RoundingMode.HALF_UP);
	}

	private BigDecimal sumPaidRefunds(Integer bookingId) {
		return sumRefundRows(bookingId, IConstants.CASH_STATUS_PAID, null);
	}

	private BigDecimal sumPendingRefunds(Integer bookingId,
			Integer excludedEntryId) {
		return sumRefundRows(bookingId,
				IConstants.CASH_STATUS_PENDING, excludedEntryId);
	}

	private BigDecimal sumRefundRows(Integer bookingId, String status,
			Integer excludedEntryId) {
		if (bookingId == null) {
			return BigDecimal.ZERO;
	 }
	 String jpql = "SELECT c FROM CashEntry c "
				+ "WHERE c.bookingId = :bookingId "
				+ "AND c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.status = :status";
		if (excludedEntryId != null) {
			jpql += " AND c.entryId <> :excludedEntryId";
	 }
	 jakarta.persistence.TypedQuery<CashEntry> query =
				em.createQuery(jpql, CashEntry.class)
					.setParameter("bookingId", bookingId)
					.setParameter("direction", IConstants.CASH_OUT)
					.setParameter("entryType", IConstants.ENTRY_REFUND)
					.setParameter("status", status);
	 if (excludedEntryId != null) {
			query.setParameter("excludedEntryId", excludedEntryId);
	 }
	 return sum(query.getResultList());
	}

	private void writeAdjustmentAudit(Integer accountantId,
			CashEntry refund, BigDecimal oldAmount, BigDecimal newAmount,
			String reason, LocalDateTime now) {
		AuditLog audit = new AuditLog();
		audit.setUserId(accountantId);
		audit.setModuleName("FINANCE");
		audit.setActionName(IConstants.ACTION_UPDATE);
		audit.setRecordId(String.valueOf(refund.getEntryId()));
		audit.setOldData("{\"amount\":" + oldAmount.toPlainString()
				+ ",\"status\":\"PENDING\"}");
		audit.setNewData("{\"amount\":" + newAmount.toPlainString()
				+ ",\"status\":\"" + refund.getStatus()
				+ "\",\"reason\":\"" + jsonEscape(reason) + "\"}");
		audit.setCreatedAt(now);
		em.persist(audit);
	}

	private String jsonEscape(String value) {
		if (value == null) {
			return "";
	 }
	 return value.replace("\\", "\\\\").replace("\"", "\\\"")
				.replace("\r", "\\r").replace("\n", "\\n");
	}

	private String formatMoney(BigDecimal amount) {
		java.text.NumberFormat formatter =
				java.text.NumberFormat.getInstance(
						java.util.Locale.forLanguageTag("vi-VN"));
		formatter.setMaximumFractionDigits(0);
		formatter.setMinimumFractionDigits(0);
		return formatter.format(amount == null ? BigDecimal.ZERO : amount)
				+ " ₫";
	}
}
