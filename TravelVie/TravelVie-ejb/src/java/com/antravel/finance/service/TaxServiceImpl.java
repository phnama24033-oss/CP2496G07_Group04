//--------------------------- MAIN ---------------------------//
//  Filename	:	TaxServiceImpl.java
//  Purpose		:	Cai dat TaxService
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
import com.antravel.common.BusinessRules;
import com.antravel.common.IConstants;
import com.antravel.common.PeriodGuard;
import com.antravel.entity.TaxDeclaration;
import com.antravel.entity.TaxRate;
import com.antravel.entity.CashEntry;
import com.antravel.entity.AuditLog;
import com.antravel.entity.UserAccount;
import com.antravel.entity.Notification;
import jakarta.ejb.Stateless;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Cài đặt TaxService. Người phụ trách module finance viết code trong file này.
 * @author Project Team
 */
@Stateless
public class TaxServiceImpl extends AbstractService
		implements TaxService {

	// Methods ---------------------------------------------------

	@Override
	public List<TaxRate> findRates() {
		return em.createQuery(
				"SELECT t FROM TaxRate t ORDER BY t.rate",
				TaxRate.class).getResultList();
	}

	@Override
	public TaxRate saveRate(TaxRate rate) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public TaxDeclaration buildDeclaration(LocalDate periodMonth,
			Integer accountantId) {
		throw new UnsupportedOperationException(
				"Vui lòng gọi calculate với mã kế toán.");
	}

	@Override
	public void fileDeclaration(Integer declarationId, Integer accountantId) {
		throw new UnsupportedOperationException(
				"Vui lòng gọi file với mã kế toán.");
	}

	@Override
	public List<TaxDeclaration> findDeclarations(Integer accountantId) {
		requireAccountant(accountantId);
		return em.createQuery(
				"SELECT t FROM TaxDeclaration t "
				+ "ORDER BY t.periodMonth DESC",
				TaxDeclaration.class).getResultList();
	}

	@Override
	public TaxDeclaration calculate(Integer accountantId,
			LocalDate periodMonth) {
		requireAccountant(accountantId);
		check(periodMonth != null,
				"Vui lòng chọn tháng cần kê khai.");
		LocalDate month = periodMonth.withDayOfMonth(1);
		LocalDate today = LocalDate.now(
				ZoneId.of("Asia/Ho_Chi_Minh")).withDayOfMonth(1);
		check(!month.isAfter(today),
				"Không thể kê khai tháng trong tương lai.");
		List<TaxDeclaration> existing = em.createQuery(
				"SELECT t FROM TaxDeclaration t "
				+ "WHERE t.periodMonth = :month",
				TaxDeclaration.class)
				.setParameter("month", month)
				.setLockMode(LockModeType.PESSIMISTIC_WRITE)
				.setMaxResults(1)
				.getResultList();
		check(existing.isEmpty()
				|| IConstants.TAX_DRAFT.equals(existing.get(0).getStatus()),
				"Tháng " + String.format("%02d", month.getMonthValue())
				+ "/" + month.getYear()
				+ " đã chốt kê khai, không thể tính lại hoặc chỉnh sửa.");
		BigDecimal outputTax = sumMonthOutput(month);
		BigDecimal inputTax = sumMonthInput(month);
		LocalDateTime now = LocalDateTime.now(
				ZoneId.of("Asia/Ho_Chi_Minh"));
		TaxDeclaration declaration;
		if (existing.isEmpty()) {
			declaration = new TaxDeclaration();
			declaration.setPeriodMonth(month);
			declaration.setStatus(IConstants.TAX_DRAFT);
			declaration.setCreatedBy(accountantId);
			declaration.setOutputTax(outputTax);
			declaration.setInputTax(inputTax);
			em.persist(declaration);
	 } else {
			declaration = existing.get(0);
			declaration.setOutputTax(outputTax);
			declaration.setInputTax(inputTax);
			declaration.setStatus(IConstants.TAX_DRAFT);
	 }
	 em.flush();
	 AuditLog audit = new AuditLog();
	 audit.setUserId(accountantId);
	 audit.setModuleName("TAX");
	 audit.setActionName(IConstants.ACTION_UPDATE);
	 audit.setRecordId(String.valueOf(declaration.getDeclarationId()));
	 audit.setOldData("{}");
	 audit.setNewData("{\"periodMonth\":\"" + month
				+ "\",\"outputTax\":" + outputTax.toPlainString()
				+ ",\"inputTax\":" + inputTax.toPlainString() + "}");
	 audit.setCreatedAt(now);
	 em.persist(audit);
	 return declaration;
	}

	@Override
	public TaxDeclaration file(Integer accountantId,
			Integer declarationId) {
		requireAccountant(accountantId);
		TaxDeclaration declaration = declarationId == null ? null
				: em.find(TaxDeclaration.class, declarationId,
						LockModeType.PESSIMISTIC_WRITE);
		check(declaration != null,
				"Không tìm thấy kỳ kê khai.");
		check(IConstants.TAX_DRAFT.equals(declaration.getStatus()),
				"Tháng " + String.format("%02d",
						declaration.getPeriodMonth().getMonthValue())
				+ "/" + declaration.getPeriodMonth().getYear()
				+ " đã chốt kê khai, không thể tính lại hoặc chỉnh sửa.");
		LocalDate previous = declaration.getPeriodMonth().minusMonths(1);
		TaxDeclaration previousDeclaration = em.createQuery(
				"SELECT t FROM TaxDeclaration t "
				+ "WHERE t.periodMonth = :month "
				+ "AND t.status = :filed",
				TaxDeclaration.class)
				.setParameter("month", previous)
				.setParameter("filed", IConstants.TAX_FILED)
				.setMaxResults(1)
				.getResultList()
				.stream().findFirst().orElse(null);
		LocalDate firstMonth = declaration.getPeriodMonth();
		check(firstMonth.getYear() > 2000
				&& (previousDeclaration != null
						|| declaration.getPeriodMonth()
								.getMonthValue() == 1
						|| declaration.getPeriodMonth().equals(
								LocalDate.now(
										ZoneId.of("Asia/Ho_Chi_Minh"))
										.withDayOfMonth(1))),
				"Tháng " + String.format("%02d", previous.getMonthValue())
				+ "/" + previous.getYear()
				+ " chưa được chốt. Vui lòng chốt tháng trước.");
		LocalDateTime now = LocalDateTime.now(
				ZoneId.of("Asia/Ho_Chi_Minh"));
		BigDecimal output = sumMonthOutput(declaration.getPeriodMonth());
		BigDecimal input = sumMonthInput(declaration.getPeriodMonth());
		int changed = em.createQuery(
				"UPDATE TaxDeclaration t "
				+ "SET t.status = :filed, t.filedAt = :now, "
				+ "t.outputTax = :output, t.inputTax = :input "
				+ "WHERE t.declarationId = :id "
				+ "AND t.status = :draft")
				.setParameter("filed", IConstants.TAX_FILED)
				.setParameter("now", now)
				.setParameter("output", output)
				.setParameter("input", input)
				.setParameter("id", declaration.getDeclarationId())
				.setParameter("draft", IConstants.TAX_DRAFT)
				.executeUpdate();
		check(changed == 1,
				"Kỳ kê khai đã được xử lý bởi người khác.");
		declaration.setStatus(IConstants.TAX_FILED);
		declaration.setFiledAt(now);
		declaration.setOutputTax(output);
		declaration.setInputTax(input);
		AuditLog audit = new AuditLog();
		audit.setUserId(accountantId);
		audit.setModuleName("TAX");
		audit.setActionName(IConstants.ACTION_UPDATE);
		audit.setRecordId(String.valueOf(declaration.getDeclarationId()));
		audit.setOldData("{\"status\":\"DRAFT\"}");
		audit.setNewData("{\"status\":\"FILED\",\"outputTax\":"
				+ output.toPlainString() + ",\"inputTax\":"
				+ input.toPlainString() + "}");
		audit.setCreatedAt(now);
		em.persist(audit);
		return declaration;
	}

	@Override
	public CashEntry recordPayment(Integer accountantId,
			Integer declarationId, BigDecimal amount,
			String referenceCode, String payMethod,
			LocalDateTime paidAt) {
		requireAccountant(accountantId);
		check(amount != null && amount.signum() > 0,
				"Số tiền nộp phải lớn hơn 0.");
		BigDecimal normalizedAmount =
				TaxPaymentRules.normalizeAmount(amount);
		check(normalizedAmount.signum() > 0,
				"Số tiền nộp phải lớn hơn 0 sau khi làm tròn.");
		check(referenceCode != null && !referenceCode.trim().isEmpty(),
				"Vui lòng nhập mã chứng từ nộp thuế.");
		check(BusinessRules.PAYMENT_METHOD_CASH.equals(payMethod)
				|| BusinessRules.PAYMENT_METHOD_BANK_TRANSFER.equals(payMethod),
				"Phương thức nộp thuế không hợp lệ.");
		check(paidAt != null,
				"Vui lòng nhập thời điểm nộp thuế.");
		TaxDeclaration declaration = declarationId == null ? null
				: em.find(TaxDeclaration.class, declarationId,
						LockModeType.PESSIMISTIC_WRITE);
		check(declaration != null
				&& IConstants.TAX_FILED.equals(declaration.getStatus()),
				"Chỉ ghi nhận nộp thuế cho kỳ đã chốt.");
		BigDecimal paidAmount = em.createQuery(
				"SELECT COALESCE(SUM(CASE WHEN c.direction = :out "
				+ "THEN c.amount ELSE -c.amount END), 0) "
				+ "FROM CashEntry c "
				+ "WHERE c.taxDeclarationId = :declarationId "
				+ "AND c.entryType = :tax "
				+ "AND c.direction IN (:in, :out) "
				+ "AND c.status = :paid",
				BigDecimal.class)
				.setParameter("declarationId",
						declaration.getDeclarationId())
				.setParameter("tax", IConstants.ENTRY_TAX)
				.setParameter("in", IConstants.CASH_IN)
				.setParameter("out", IConstants.CASH_OUT)
				.setParameter("paid", IConstants.CASH_STATUS_PAID)
				.getSingleResult();
		BigDecimal remaining = TaxPaymentRules.remainingToPay(
				declaration, paidAmount);
		check(TaxPaymentRules.isWithinRemaining(
						normalizedAmount, remaining),
				remaining.signum() == 0
						? "Kỳ kê khai không còn số thuế phải nộp."
						: "Số tiền nộp vượt số còn phải nộp ("
								+ remaining.toPlainString() + " ₫).");
		LocalDateTime now = LocalDateTime.now(
				ZoneId.of("Asia/Ho_Chi_Minh"));
		check(!paidAt.isAfter(now),
				"Ngày giờ không được ở tương lai.");
		String code = referenceCode.trim();
		Long used = em.createQuery(
				"SELECT COUNT(c) FROM CashEntry c "
				+ "WHERE c.referenceCode = :code",
				Long.class).setParameter("code", code)
				.getSingleResult();
		check(used == null || used == 0,
				"Mã giao dịch " + code + " đã được sử dụng.");
		CashEntry entry = new CashEntry();
		entry.setDirection(IConstants.CASH_OUT);
		entry.setEntryType(IConstants.ENTRY_TAX);
		entry.setStatus(IConstants.CASH_STATUS_PAID);
		entry.setAmount(normalizedAmount);
		entry.setTaxRate(BigDecimal.ZERO);
		entry.setTaxDeclarationId(declaration.getDeclarationId());
		entry.setPayMethod(payMethod);
		entry.setReferenceCode(code);
		entry.setCreatedBy(accountantId);
		entry.setEntryAt(paidAt);
		entry.setReconciledAt(now);
		entry.setNote("Nộp thuế kỳ "
				+ String.format("%02d", declaration.getPeriodMonth()
						.getMonthValue())
				+ "/" + declaration.getPeriodMonth().getYear()
				+ ". Không áp dụng kê khai bổ sung.");
		em.persist(entry);
		em.flush();
		AuditLog audit = new AuditLog();
		audit.setUserId(accountantId);
		audit.setModuleName("TAX");
		audit.setActionName(IConstants.ACTION_INSERT);
		audit.setRecordId(String.valueOf(entry.getEntryId()));
		audit.setOldData("{}");
		audit.setNewData("{\"entryType\":\"TAX\",\"periodMonth\":\""
				+ declaration.getPeriodMonth()
				+ "\",\"amount\":"
				+ entry.getAmount().toPlainString()
				+ ",\"referenceCode\":\"" + code + "\"}");
		audit.setCreatedAt(now);
		em.persist(audit);
		return entry;
	}

	@Override
	public java.util.List<CashEntry> findMonthEntries(
			Integer accountantId, LocalDate periodMonth) {
		requireAccountant(accountantId);
		if (periodMonth == null) {
			return new ArrayList<>();
	 }
	 LocalDate month = periodMonth.withDayOfMonth(1);
	 LocalDateTime from = month.atStartOfDay();
	 LocalDateTime to = month.plusMonths(1).atStartOfDay();
	 return em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.entryAt >= :from "
				+ "AND c.entryAt < :to "
				+ "ORDER BY c.entryAt DESC, c.entryId DESC",
				CashEntry.class)
				.setParameter("from", from)
				.setParameter("to", to)
				.getResultList();
	}

	@Override
	public List<CashEntry> findPayments(Integer accountantId,
			Integer declarationId) {
		requireAccountant(accountantId);
		if (declarationId == null) {
			return new ArrayList<>();
		}
		return em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.taxDeclarationId = :declarationId "
				+ "AND c.entryType = :tax "
				+ "AND c.direction IN (:in, :out) "
				+ "AND c.status = :paid "
				+ "ORDER BY c.entryAt DESC, c.entryId DESC",
				CashEntry.class)
				.setParameter("declarationId", declarationId)
				.setParameter("tax", IConstants.ENTRY_TAX)
				.setParameter("in", IConstants.CASH_IN)
				.setParameter("out", IConstants.CASH_OUT)
				.setParameter("paid", IConstants.CASH_STATUS_PAID)
				.getResultList();
	}

	@Override
	public TaxDeclaration findDeclaration(Integer accountantId,
			Integer declarationId) {
		requireAccountant(accountantId);
		return declarationId == null ? null
				: em.find(TaxDeclaration.class, declarationId);
	}

	@Override
	public Map<LocalDate, TaxDeclaration> calculateMonthlyMap(
			Integer accountantId, LocalDate fromMonth,
			LocalDate toMonth) {
		requireAccountant(accountantId);
		Map<LocalDate, TaxDeclaration> result = new LinkedHashMap<>();
		if (fromMonth == null || toMonth == null
				|| fromMonth.isAfter(toMonth)) {
			return result;
	 }
	 LocalDate month = fromMonth.withDayOfMonth(1);
	 LocalDate end = toMonth.withDayOfMonth(1);
	 while (!month.isAfter(end)) {
			result.put(month, em.createQuery(
					"SELECT t FROM TaxDeclaration t "
					+ "WHERE t.periodMonth = :month",
					TaxDeclaration.class)
					.setParameter("month", month)
					.setMaxResults(1)
					.getResultList()
					.stream().findFirst().orElse(null));
			month = month.plusMonths(1);
	 }
	 return result;
	}

	private BigDecimal sumMonthOutput(LocalDate month) {
		LocalDateTime from = month.atStartOfDay();
		LocalDateTime to = month.plusMonths(1).atStartOfDay();
		List<CashEntry> entries = em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.entryAt >= :from "
				+ "AND c.entryAt < :to "
				+ "AND c.status = :paid "
				+ "AND c.direction IN (:in,:out)",
				CashEntry.class)
				.setParameter("from", from)
				.setParameter("to", to)
				.setParameter("paid", IConstants.CASH_STATUS_PAID)
				.setParameter("in", IConstants.CASH_IN)
				.setParameter("out", IConstants.CASH_OUT)
				.getResultList();
	 BigDecimal sum = BigDecimal.ZERO;
	 for (CashEntry entry : entries) {
			if (IConstants.CASH_IN.equals(entry.getDirection())
					&& IConstants.ENTRY_BOOKING.equals(entry.getEntryType())) {
				sum = sum.add(taxAmount(entry));
		 } else if (IConstants.CASH_OUT.equals(entry.getDirection())
					&& IConstants.ENTRY_REFUND.equals(entry.getEntryType())) {
				sum = sum.subtract(taxAmount(entry));
		 }
	 }
	 return sum.setScale(0, RoundingMode.HALF_UP);
	}

	private BigDecimal sumMonthInput(LocalDate month) {
		LocalDateTime from = month.atStartOfDay();
		LocalDateTime to = month.plusMonths(1).atStartOfDay();
		List<CashEntry> entries = em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.entryAt >= :from "
				+ "AND c.entryAt < :to "
				+ "AND c.status = :paid "
				+ "AND c.direction = :out "
				+ "AND c.entryType IN (:partner,:event,:other)",
				CashEntry.class)
				.setParameter("from", from)
				.setParameter("to", to)
				.setParameter("paid", IConstants.CASH_STATUS_PAID)
				.setParameter("out", IConstants.CASH_OUT)
				.setParameter("partner", IConstants.ENTRY_PARTNER)
				.setParameter("event", IConstants.ENTRY_EVENT)
				.setParameter("other", IConstants.ENTRY_OTHER)
				.getResultList();
	 BigDecimal sum = BigDecimal.ZERO;
	 for (CashEntry entry : entries) {
			sum = sum.add(taxAmount(entry));
	 }
	 return sum.setScale(0, RoundingMode.HALF_UP);
	}

	private BigDecimal taxAmount(CashEntry entry) {
		if (entry.getTaxAmount() != null) {
			return entry.getTaxAmount();
	 }
	 if (entry.getAmount() == null
				|| entry.getTaxRate() == null
				|| entry.getTaxRate().signum() == 0) {
			return BigDecimal.ZERO;
	 }
	 return entry.getAmount()
				.multiply(entry.getTaxRate())
				.divide(BigDecimal.valueOf(100).add(entry.getTaxRate()),
						0, RoundingMode.HALF_UP);
	}

	private void requireAccountant(Integer accountantId) {
		UserAccount user = accountantId == null ? null
				: em.find(UserAccount.class, accountantId);
		check(user != null
				&& IConstants.USER_ACTIVE.equals(user.getStatus())
				&& (IConstants.ROLE_ACCOUNTANT.equals(user.getRoleName())
					|| IConstants.ROLE_ADMIN.equals(user.getRoleName())),
				"Bạn không có quyền thực hiện thao tác này.");
	}
}
