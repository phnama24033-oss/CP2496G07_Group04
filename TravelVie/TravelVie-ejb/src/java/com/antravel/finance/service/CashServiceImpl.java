//--------------------------- MAIN ---------------------------//
//  Filename	:	CashServiceImpl.java
//  Purpose		:	Cai dat CashService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.finance.service;

import com.antravel.common.AbstractService;
import com.antravel.common.IConstants;
import com.antravel.common.PeriodGuard;
import com.antravel.entity.CashEntry;
import com.antravel.entity.AuditLog;
import com.antravel.entity.EventPlan;
import com.antravel.entity.TaxDeclaration;
import com.antravel.entity.TaxRate;
import com.antravel.entity.UserAccount;
import jakarta.ejb.Stateless;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Cài đặt CashService. Người phụ trách module finance viết code trong file này.
 * @author Project Team
 */
@Stateless
public class CashServiceImpl extends AbstractService
		implements CashService {

	// Methods ---------------------------------------------------

	@Override
	public CashEntry recordPayment(Integer bookingId, BigDecimal amount,
			String payMethod, String referenceCode, Integer userId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void confirmPayment(Integer entryId, Integer accountantId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void markFailed(Integer entryId, Integer accountantId, String note) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void reconcile(Integer entryId, Integer accountantId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public CashEntry refund(Integer bookingId, BigDecimal amount,
			Integer accountantId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public CashEntry recordEntry(CashEntry entry) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<CashEntry> findEntries(String entryType, LocalDateTime fromTime,
			LocalDateTime toTime) {
		StringBuilder jpql = new StringBuilder(
				"SELECT c FROM CashEntry c WHERE 1=1");
		if (entryType != null && !entryType.isBlank()) {
			jpql.append(" AND c.entryType = :entryType");
	 }
	 if (fromTime != null) {
			jpql.append(" AND c.entryAt >= :fromTime");
	 }
	 if (toTime != null) {
			jpql.append(" AND c.entryAt < :toTime");
	 }
	 jpql.append(" ORDER BY c.entryAt DESC, c.entryId DESC");
	 jakarta.persistence.TypedQuery<CashEntry> query =
				em.createQuery(jpql.toString(), CashEntry.class);
		if (entryType != null && !entryType.isBlank()) {
			query.setParameter("entryType", entryType);
	 }
	 if (fromTime != null) {
			query.setParameter("fromTime", fromTime);
	 }
	 if (toTime != null) {
			query.setParameter("toTime", toTime);
	 }
	 return query.getResultList();
	}

	@Override
	public List<CashEntry> findByBooking(Integer bookingId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<CashEntry> findPending() {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<CashEntry> findLedgerEntries(Integer accountantId,
			LocalDateTime fromTime, LocalDateTime toTime) {
		requireAccountantOrAdmin(accountantId);
		StringBuilder jpql = new StringBuilder(
				"SELECT c FROM CashEntry c WHERE 1=1");
		if (fromTime != null) {
			jpql.append(" AND c.entryAt >= :fromTime");
	 }
	 if (toTime != null) {
			jpql.append(" AND c.entryAt < :toTime");
	 }
	 jpql.append(" ORDER BY c.entryAt DESC, c.entryId DESC");
	 jakarta.persistence.TypedQuery<CashEntry> query =
				em.createQuery(jpql.toString(), CashEntry.class);
	 if (fromTime != null) {
			query.setParameter("fromTime", fromTime);
	 }
	 if (toTime != null) {
			query.setParameter("toTime", toTime);
	 }
	 return query.getResultList();
	}

	@Override
	public BigDecimal sumPaidEventExpenses(Integer actorId,
			Integer eventId) {
		UserAccount actor = actorId == null ? null
				: em.find(UserAccount.class, actorId);
		EventPlan event = eventId == null ? null
				: em.find(EventPlan.class, eventId);
		boolean financeRole = actor != null
				&& (IConstants.ROLE_ADMIN.equals(actor.getRoleName())
				|| IConstants.ROLE_ACCOUNTANT.equals(actor.getRoleName()));
		boolean eventOperator = actor != null && event != null
				&& IConstants.ROLE_OPERATOR.equals(actor.getRoleName())
				&& actorId.equals(event.getOperatorId());

		check(actor != null && IConstants.USER_ACTIVE.equals(actor.getStatus())
				&& event != null && (financeRole || eventOperator),
				"Bạn không có quyền xem chi phí thực tế của sự kiện này.");
		return em.createQuery("SELECT COALESCE(SUM(c.amount + "
				+ "COALESCE(c.taxAmount, c.amount * 0)), 0) "
				+ "FROM CashEntry c "
				+ "WHERE c.eventId = :eventId AND c.entryType = :entryType "
				+ "AND c.direction = :direction AND c.status = :status",
				BigDecimal.class)
				.setParameter("eventId", eventId)
				.setParameter("entryType", IConstants.ENTRY_EVENT)
				.setParameter("direction", IConstants.CASH_OUT)
				.setParameter("status", IConstants.CASH_STATUS_PAID)
				.getSingleResult();
	}

	@Override
	public Map<Integer, BigDecimal> findPaidEventExpenseTotals(
			Integer accountantId) {
		requireAccountantOrAdmin(accountantId);
		List<Object[]> rows = em.createQuery(
				"SELECT c.eventId, SUM(c.amount + "
				+ "COALESCE(c.taxAmount, c.amount * 0)) FROM CashEntry c "
				+ "WHERE c.eventId IS NOT NULL "
				+ "AND c.entryType = :entryType "
				+ "AND c.direction = :direction AND c.status = :status "
				+ "GROUP BY c.eventId", Object[].class)
				.setParameter("entryType", IConstants.ENTRY_EVENT)
				.setParameter("direction", IConstants.CASH_OUT)
				.setParameter("status", IConstants.CASH_STATUS_PAID)
				.getResultList();
		Map<Integer, BigDecimal> totals =
				new LinkedHashMap<Integer, BigDecimal>();

		for (Object[] row : rows) {
			totals.put((Integer) row[0], (BigDecimal) row[1]);
		}
		return totals;
	}

	@Override
	public List<TaxRate> findTaxRates(Integer accountantId) {
		requireAccountantOrAdmin(accountantId);
		return em.createQuery(
				"SELECT t FROM TaxRate t "
				+ "WHERE t.isActive = TRUE "
				+ "ORDER BY t.rate ASC",
				TaxRate.class).getResultList();
	}

	@Override
	public CashEntry recordLedgerEntry(Integer accountantId,
			CashEntry entry) {
		requireAccountantOrAdmin(accountantId);
		check(entry != null,
				"Số tiền phải lớn hơn 0.");
		check(IConstants.CASH_IN.equals(entry.getDirection())
				|| IConstants.CASH_OUT.equals(entry.getDirection()),
				"Hướng thu/chi không hợp lệ.");
		check(IConstants.ENTRY_OTHER.equals(entry.getEntryType())
				|| IConstants.ENTRY_EVENT.equals(entry.getEntryType()),
				"Loại " + entry.getEntryType()
				+ " được tạo từ chức năng khác, không thể nhập thủ công tại đây.");
		check(entry.getAmount() != null
				&& entry.getAmount().compareTo(BigDecimal.ZERO) > 0,
				"Số tiền phải lớn hơn 0.");
		check(entry.getTaxRate() != null
				&& entry.getTaxRate().compareTo(BigDecimal.ZERO) >= 0
				&& entry.getTaxRate().compareTo(BigDecimal.valueOf(100)) <= 0,
				"Thuế suất không hợp lệ.");
		check(entry.getEntryAt() != null,
				"Vui lòng nhập ngày giờ.");
		check(!entry.getEntryAt().isAfter(
				LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"))),
				"Ngày giờ không được ở tương lai.");
		PeriodGuard.checkOpen(em, entry.getEntryAt());
		checkClosedMonth(entry.getEntryAt());

		String normalizedReference = entry.getReferenceCode() == null
				? "" : entry.getReferenceCode().trim();
		if (!normalizedReference.isEmpty()) {
			Long duplicate = em.createQuery(
					"SELECT COUNT(c) FROM CashEntry c "
					+ "WHERE c.referenceCode = :referenceCode",
					Long.class)
					.setParameter("referenceCode", normalizedReference)
					.getSingleResult();
			check(duplicate == null || duplicate == 0,
					"Mã tham chiếu " + normalizedReference
					+ " đã tồn tại.");
	 }

		CashEntry saved = new CashEntry();
		saved.setDirection(entry.getDirection());
		saved.setEntryType(entry.getEntryType());
		saved.setStatus(IConstants.CASH_STATUS_PAID);
		saved.setAmount(entry.getAmount().setScale(0,
				RoundingMode.HALF_UP));
		saved.setTaxRate(entry.getTaxRate().setScale(0,
				RoundingMode.HALF_UP));
		saved.setPayMethod(entry.getPayMethod());
		saved.setReferenceCode(normalizedReference.isEmpty()
				? "TV-LEDGER-" + java.util.UUID.randomUUID().toString()
						.substring(0, 8).toUpperCase()
				: normalizedReference);
		saved.setNote(entry.getNote());
		saved.setCreatedBy(accountantId);
		saved.setEntryAt(entry.getEntryAt());
		em.persist(saved);
		em.flush();
		AuditLog audit = new AuditLog();
		audit.setUserId(accountantId);
		audit.setModuleName("FINANCE");
		audit.setActionName(IConstants.ACTION_INSERT);
		audit.setRecordId(String.valueOf(saved.getEntryId()));
		audit.setOldData("{}");
		audit.setNewData("{\"status\":\"PAID\",\"direction\":\""
				+ saved.getDirection() + "\",\"entryType\":\""
				+ saved.getEntryType() + "\",\"amount\":"
				+ saved.getAmount().toPlainString()
				+ ",\"referenceCode\":\""
				+ jsonEscape(saved.getReferenceCode()) + "\"}");
		audit.setCreatedAt(LocalDateTime.now(
				ZoneId.of("Asia/Ho_Chi_Minh")));
		em.persist(audit);
		return saved;
	}

	@Override
	public CashEntry updatePendingEntryNote(Integer accountantId,
			Integer entryId, String note) {
		requireAccountantOrAdmin(accountantId);
		CashEntry entry = entryId == null ? null
				: em.find(CashEntry.class, entryId,
						LockModeType.PESSIMISTIC_WRITE);
		check(entry != null,
				"Giao dịch không tồn tại.");
		check(IConstants.CASH_STATUS_PENDING.equals(entry.getStatus()),
				"Khoản đã thanh toán không thể sửa. "
				+ "Hãy dùng 'Tạo dòng bù trừ'.");
		checkClosedMonth(entry.getEntryAt());
		String oldNote = entry.getNote();
		entry.setNote(note == null ? null : note.trim());
		AuditLog audit = new AuditLog();
		audit.setUserId(accountantId);
		audit.setModuleName("FINANCE");
		audit.setActionName(IConstants.ACTION_UPDATE);
		audit.setRecordId(String.valueOf(entryId));
		audit.setOldData("{\"note\":\""
				+ jsonEscape(oldNote) + "\"}");
		audit.setNewData("{\"note\":\""
				+ jsonEscape(entry.getNote()) + "\"}");
		audit.setCreatedAt(LocalDateTime.now(
				ZoneId.of("Asia/Ho_Chi_Minh")));
		em.persist(audit);
		return entry;
	}

	@Override
	public CashEntry createOffsetEntry(Integer accountantId,
			Integer entryId, String reason) {
		requireAccountantOrAdmin(accountantId);
		CashEntry original = entryId == null ? null
				: em.find(CashEntry.class, entryId,
						LockModeType.PESSIMISTIC_WRITE);
		check(original != null,
				"Giao dịch không tồn tại.");
		check(IConstants.CASH_STATUS_PAID.equals(original.getStatus()),
				"Chỉ dòng đã thanh toán mới tạo dòng bù trừ.");
		checkClosedMonth(original.getEntryAt());
		if (IConstants.ENTRY_TAX.equals(original.getEntryType())) {
			check(IConstants.CASH_OUT.equals(original.getDirection()),
					"Chỉ khoản nộp thuế gốc mới được tạo dòng bù trừ.");
			Long existingOffsets = em.createQuery(
					"SELECT COUNT(c) FROM CashEntry c "
					+ "WHERE c.referenceCode LIKE :prefix",
					Long.class)
					.setParameter("prefix",
							"TV-OFFSET-" + entryId + "-%")
					.getSingleResult();
			check(existingOffsets == null || existingOffsets == 0,
					"Khoản nộp thuế này đã có dòng bù trừ.");
		}

		CashEntry offset = new CashEntry();
		offset.setDirection(IConstants.CASH_IN.equals(original.getDirection())
				? IConstants.CASH_OUT : IConstants.CASH_IN);
		offset.setEntryType(original.getEntryType());
		offset.setStatus(IConstants.CASH_STATUS_PAID);
		offset.setAmount(original.getAmount());
		offset.setTaxRate(original.getTaxRate());
		offset.setTaxDeclarationId(original.getTaxDeclarationId());
		offset.setPayMethod(original.getPayMethod());
		offset.setReferenceCode("TV-OFFSET-" + entryId + "-"
				+ java.util.UUID.randomUUID().toString()
						.substring(0, 8).toUpperCase());
		offset.setBookingId(original.getBookingId());
		offset.setDepartureId(original.getDepartureId());
		offset.setCreatedBy(accountantId);
		offset.setNote("Bù trừ dòng " + original.getReferenceCode()
				+ (reason == null || reason.trim().isEmpty()
						? "" : ": " + reason.trim()));
		offset.setEntryAt(LocalDateTime.now(
				ZoneId.of("Asia/Ho_Chi_Minh")));
		em.persist(offset);
		em.flush();
		AuditLog audit = new AuditLog();
		audit.setUserId(accountantId);
		audit.setModuleName("FINANCE");
		audit.setActionName(IConstants.ACTION_INSERT);
		audit.setRecordId(String.valueOf(offset.getEntryId()));
		audit.setOldData("{\"originalEntryId\":" + entryId + "}");
		audit.setNewData("{\"offsetReference\":\""
				+ jsonEscape(offset.getReferenceCode())
				+ "\",\"amount\":"
				+ offset.getAmount().toPlainString()
				+ (offset.getTaxDeclarationId() == null ? ""
						: ",\"taxDeclarationId\":"
								+ offset.getTaxDeclarationId())
				+ ",\"reason\":\""
				+ jsonEscape(reason == null ? "" : reason.trim())
				+ "\"}");
		audit.setCreatedAt(offset.getEntryAt());
		em.persist(audit);
		return offset;
	}

	private void checkClosedMonth(LocalDateTime entryAt) {
		if (entryAt == null) {
			return;
	 }
	 LocalDate month = entryAt.toLocalDate().withDayOfMonth(1);
	 List<TaxDeclaration> closed = em.createQuery(
				"SELECT t FROM TaxDeclaration t "
				+ "WHERE t.periodMonth = :month "
				+ "AND t.status = :status",
				TaxDeclaration.class)
				.setParameter("month", month)
				.setParameter("status", IConstants.TAX_FILED)
				.setMaxResults(1)
				.getResultList();
	 check(closed.isEmpty(),
				"Không thể thêm hoặc sửa khoản thuộc tháng "
				+ String.format("%02d", month.getMonthValue())
				+ "/" + month.getYear()
				+ " vì tháng này đã chốt kê khai.");
	}

	private void requireAccountantOrAdmin(Integer userId) {
		UserAccount user = userId == null
				? null : em.find(UserAccount.class, userId);
		check(user != null
				&& IConstants.USER_ACTIVE.equals(user.getStatus())
				&& (IConstants.ROLE_ACCOUNTANT.equals(user.getRoleName())
					|| IConstants.ROLE_ADMIN.equals(user.getRoleName())),
				"Bạn không có quyền thực hiện thao tác này.");
	}

	private String jsonEscape(String value) {
	 if (value == null) {
			return "";
	 }
	 return value.replace("\\", "\\\\").replace("\"", "\\\"")
				.replace("\r", "\\r").replace("\n", "\\n");
	}

	@Override
	public List<CashEntry> findUnreconciledIncome(Integer accountantId) {
		UserAccount user = accountantId == null
				? null : em.find(UserAccount.class, accountantId);
		check(user != null && IConstants.USER_ACTIVE.equals(user.getStatus())
				&& (IConstants.ROLE_ACCOUNTANT.equals(user.getRoleName())
				|| IConstants.ROLE_ADMIN.equals(user.getRoleName())),
				"Bạn không có quyền thực hiện thao tác này.");
		return em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.status = :status AND c.reconciledAt IS NULL "
				+ "ORDER BY c.entryAt DESC", CashEntry.class)
				.setParameter("direction", IConstants.CASH_IN)
				.setParameter("entryType", IConstants.ENTRY_BOOKING)
				.setParameter("status", IConstants.CASH_STATUS_PAID)
				.getResultList();
	}

	@Override
	public List<CashEntry> findPendingRefundRequests(Integer accountantId) {
		UserAccount user = accountantId == null
				? null : em.find(UserAccount.class, accountantId);
		check(user != null && IConstants.USER_ACTIVE.equals(user.getStatus())
				&& (IConstants.ROLE_ACCOUNTANT.equals(user.getRoleName())
				|| IConstants.ROLE_ADMIN.equals(user.getRoleName())),
				"Bạn không có quyền thực hiện thao tác này.");
		return em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.status = :status "
				+ "ORDER BY c.entryAt DESC, c.entryId DESC",
				CashEntry.class)
				.setParameter("direction", IConstants.CASH_OUT)
				.setParameter("entryType", IConstants.ENTRY_REFUND)
				.setParameter("status", IConstants.CASH_STATUS_PENDING)
				.getResultList();
	}
}
