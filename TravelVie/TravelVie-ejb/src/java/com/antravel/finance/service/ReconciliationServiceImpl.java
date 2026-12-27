package com.antravel.finance.service;

import com.antravel.common.AbstractService;
import com.antravel.common.BusinessRules;
import com.antravel.common.IConstants;
import com.antravel.entity.AuditLog;
import com.antravel.entity.CashEntry;
import com.antravel.entity.Booking;
import com.antravel.entity.Notification;
import com.antravel.entity.TaxDeclaration;
import com.antravel.entity.UserAccount;
import jakarta.ejb.Stateless;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Stateless
public class ReconciliationServiceImpl extends AbstractService
		implements ReconciliationService {

	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");
	private static final DateTimeFormatter DATE_FORMAT =
			DateTimeFormatter.ofPattern("dd/MM/yyyy");
	private static final int MAX_FILE_BYTES = 5 * 1024 * 1024;

	@Override
	public ReconciliationView.ReconciliationResult parseStatement(
			Integer accountantId, byte[] csvBytes, String fileName) {
		requireAccountantOrAdmin(accountantId);
		if (csvBytes == null || csvBytes.length == 0) {
			throw new com.antravel.common.BusinessException(
					"Vui lòng chọn file sao kê (.csv).");
		}
		if (csvBytes.length > MAX_FILE_BYTES) {
			throw new com.antravel.common.BusinessException(
					"File vượt quá 5 MB.");
		}
		if (fileName == null
				|| !fileName.toLowerCase(Locale.ROOT).endsWith(".csv")) {
			throw new com.antravel.common.BusinessException(
					"Vui lòng chọn file sao kê (.csv).");
		}
		String text = new String(csvBytes, StandardCharsets.UTF_8);
		String[] lines = text.replace("\r\n", "\n").replace('\r', '\n')
				.split("\n", -1);
		if (lines.length == 0) {
			throw new com.antravel.common.BusinessException(
					"Vui lòng chọn file sao kê (.csv).");
		}
		String[] headers = splitCsvLine(lines[0]);
		Map<String, Integer> columnIndex = new HashMap<>();
		List<String> missing = new ArrayList<>();
		for (String required : List.of(
				"referenceCode", "amount", "date")) {
			int index = findHeader(headers, required);
			if (index < 0) {
				missing.add(required);
			} else {
				columnIndex.put(required, index);
			}
		}
		if (!missing.isEmpty()) {
			throw new com.antravel.common.BusinessException(
					"File thiếu cột bắt buộc: "
					+ String.join(", ", missing) + ".");
		}

		List<ReconciliationView.StatementLine> preview = new ArrayList<>();
		Map<String, Integer> duplicates = new LinkedHashMap<>();
		for (int index = 1; index < lines.length; index++) {
			if (lines[index] == null || lines[index].trim().isEmpty()) {
				continue;
			}
			String[] values = splitCsvLine(lines[index]);
			int lineNumber = index + 1;
			String rawCode = valueAt(values,
					columnIndex.get("referenceCode"));
			String normalizedCode = normalizeReference(rawCode);
			String rawAmount = valueAt(values,
					columnIndex.get("amount"));
			String rawDate = valueAt(values,
					columnIndex.get("date"));
			String error = null;
			if (normalizedCode.isEmpty()) {
				error = "Dòng " + lineNumber
						+ ": mã giao dịch trống.";
			}
			BigDecimal amount = null;
			if (error == null) {
				try {
					String normalizedAmount = rawAmount.trim()
							.replace(".", "")
							.replace(",", ".")
							.replace(" ₫", "")
							.replace("₫", "");
					amount = new BigDecimal(normalizedAmount)
							.setScale(0, RoundingMode.HALF_UP);
					if (amount.signum() < 0) {
						throw new NumberFormatException();
					}
				} catch (NumberFormatException e) {
					error = "Dòng " + lineNumber
							+ ": số tiền không hợp lệ.";
				}
			}
			LocalDate date = null;
			if (error == null) {
				try {
					date = LocalDate.parse(rawDate.trim(), DATE_FORMAT);
				} catch (DateTimeParseException e) {
					error = "Dòng " + lineNumber
							+ ": ngày không hợp lệ (định dạng dd/MM/yyyy).";
				}
			}
			if (error == null
					&& !normalizedCode.isEmpty()) {
				duplicates.put(normalizedCode,
						duplicates.getOrDefault(normalizedCode, 0) + 1);
			}
			preview.add(new ReconciliationView.StatementLine(
					lineNumber, normalizedCode, amount, date, error));
		}
		for (Map.Entry<String, Integer> duplicate
				: duplicates.entrySet()) {
			if (duplicate.getValue() > 1) {
				throw new com.antravel.common.BusinessException(
						"Mã " + duplicate.getKey() + " xuất hiện "
						+ duplicate.getValue() + " lần trong file.");
			}
		}
		return new ReconciliationView.ReconciliationResult(
				List.of(), List.of(), List.of(), List.of(), preview);
	}

	@Override
	public ReconciliationView.ReconciliationResult match(
			Integer accountantId,
			List<ReconciliationView.StatementLine> lines,
			LocalDate fromDate, LocalDate toDate) {
		requireAccountantOrAdmin(accountantId);
		if (fromDate != null && toDate != null
				&& fromDate.isAfter(toDate)) {
			throw new com.antravel.common.BusinessException(
					"Khoảng ngày không hợp lệ: ngày bắt đầu phải trước ngày kết thúc.");
		}
		List<ReconciliationView.StatementLine> validLines =
				new ArrayList<>();
		if (lines != null) {
			for (ReconciliationView.StatementLine line : lines) {
				if (line.getError() == null
						&& line.getReferenceCode() != null
						&& !line.getReferenceCode().isEmpty()) {
					validLines.add(line);
				}
			}
		}
		List<CashEntry> systemEntries = em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.status = :paid "
				+ "AND c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.reconciledAt IS NULL",
				CashEntry.class)
				.setParameter("paid", IConstants.CASH_STATUS_PAID)
				.setParameter("direction", IConstants.CASH_IN)
				.setParameter("entryType", IConstants.ENTRY_BOOKING)
				.getResultList();
		Map<String, CashEntry> systemByReference = new HashMap<>();
		for (CashEntry entry : systemEntries) {
			if (entry.getEntryAt() != null
					&& fromDate != null
					&& entry.getEntryAt().toLocalDate().isBefore(fromDate)) {
				continue;
			}
			if (entry.getEntryAt() != null
					&& toDate != null
					&& entry.getEntryAt().toLocalDate().isAfter(toDate)) {
				continue;
			}
			systemByReference.put(normalizeReference(
					entry.getReferenceCode()), entry);
		}
		List<ReconciliationView.MatchedLine> matched = new ArrayList<>();
		List<ReconciliationView.MatchedLine> mismatch = new ArrayList<>();
		List<ReconciliationView.StatementLine> missingSystem =
				new ArrayList<>();
		for (ReconciliationView.StatementLine line : validLines) {
			CashEntry entry = systemByReference.remove(
					line.getReferenceCode());
			if (entry == null) {
				missingSystem.add(line);
			} else if (entry.getAmount() != null
					&& entry.getAmount().compareTo(
							line.getAmount()) == 0) {
				matched.add(new ReconciliationView.MatchedLine(
						line, entry, entry.getAmount(), "MATCHED"));
			} else {
				mismatch.add(new ReconciliationView.MatchedLine(
						line, entry,
						entry.getAmount() == null ? BigDecimal.ZERO
								: entry.getAmount(),
						"MISMATCH"));
			}
		}
		List<CashEntry> missingStatement = new ArrayList<>();
		missingStatement.addAll(systemByReference.values());
		return new ReconciliationView.ReconciliationResult(
				matched, mismatch, missingSystem, missingStatement,
				validLines);
	}

	@Override
	public int confirmMatched(Integer accountantId,
			List<Integer> cashEntryIds) {
		requireAccountantOrAdmin(accountantId);
		if (cashEntryIds == null || cashEntryIds.isEmpty()) {
			throw new com.antravel.common.BusinessException(
					"Chưa chọn dòng nào để xác nhận.");
		}
		int changed = 0;
		int alreadyReconciled = 0;
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		for (Integer entryId : cashEntryIds) {
			CashEntry entry = em.find(CashEntry.class, entryId,
					LockModeType.PESSIMISTIC_WRITE);
			if (entry == null
					|| !IConstants.CASH_STATUS_PAID.equals(entry.getStatus())) {
				continue;
			}
			int count = em.createQuery(
					"UPDATE CashEntry c SET c.reconciledAt = :now "
					+ "WHERE c.entryId = :entryId "
					+ "AND c.status = :paid "
					+ "AND c.reconciledAt IS NULL")
					.setParameter("now", now)
					.setParameter("entryId", entryId)
					.setParameter("paid", IConstants.CASH_STATUS_PAID)
					.executeUpdate();
			if (count == 1) {
				entry.setReconciledAt(now);
				AuditLog audit = new AuditLog();
				audit.setUserId(accountantId);
				audit.setModuleName("FINANCE");
				audit.setActionName(IConstants.ACTION_UPDATE);
				audit.setRecordId(String.valueOf(entryId));
				audit.setOldData("{\"reconciledAt\":null}");
				audit.setNewData("{\"reconciledAt\":\"" + now + "\"}");
				audit.setCreatedAt(now);
				em.persist(audit);
				changed++;
			} else {
				alreadyReconciled++;
			}
		}
		if (alreadyReconciled > 0 && changed == 0) {
			throw new com.antravel.common.BusinessException(
					alreadyReconciled
					+ " dòng đã được đối chiếu trước đó và được bỏ qua.");
		}
		return changed;
	}

	@Override
	public int reconcileCashEntries(Integer accountantId,
			List<Integer> entryIds) {
		return confirmMatched(accountantId, entryIds);
	}

	@Override
	public int confirmEntry(Integer accountantId, Integer entryId,
			String note) {
		requireAccountantOrAdmin(accountantId);
		CashEntry entry = entryId == null ? null
				: em.find(CashEntry.class, entryId,
						LockModeType.PESSIMISTIC_WRITE);
		check(entry != null,
				"Không tìm thấy khoản thu. Có thể dữ liệu đã bị xóa.");
		check(IConstants.CASH_STATUS_PAID.equals(entry.getStatus()),
				"Khoản thu này đã được đối chiếu.");
		check(entry.getReconciledAt() == null,
				"Khoản thu này đã được đối chiếu.");
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		int changed = em.createQuery(
				"UPDATE CashEntry c SET c.reconciledAt = :now "
				+ "WHERE c.entryId = :entryId "
				+ "AND c.status = :paid "
				+ "AND c.reconciledAt IS NULL")
				.setParameter("now", now)
				.setParameter("entryId", entryId)
				.setParameter("paid", IConstants.CASH_STATUS_PAID)
				.executeUpdate();
		check(changed == 1,
				"Khoản thu này đã được đối chiếu.");
		entry.setReconciledAt(now);
		AuditLog audit = new AuditLog();
		audit.setUserId(accountantId);
		audit.setModuleName("FINANCE");
		audit.setActionName(IConstants.ACTION_UPDATE);
		audit.setRecordId(String.valueOf(entryId));
		audit.setOldData("{\"reconciledAt\":null}");
		audit.setNewData("{\"reconciledAt\":\"" + now
				+ "\",\"confirmedBy\":" + accountantId
				+ ",\"note\":\""
				+ jsonEscapeReason(note == null ? "" : note.trim())
				+ "\"}");
		audit.setCreatedAt(now);
		em.persist(audit);
		return 1;
	}

	@Override
	public CashEntry reportMistake(Integer accountantId, Integer entryId,
			String reason) {
		requireAccountantOrAdmin(accountantId);
		check(reason != null && reason.trim().length() >= 10,
				"Vui lòng nhập lý do báo sai sót (ít nhất 10 ký tự).");
		CashEntry original = entryId == null ? null
				: em.find(CashEntry.class, entryId,
						LockModeType.PESSIMISTIC_WRITE);
		check(original != null,
				"Không tìm thấy khoản thu. Có thể dữ liệu đã bị xóa.");
		check(IConstants.CASH_STATUS_PAID.equals(original.getStatus()),
				"Khoản thu này đã được đối chiếu.");
		check(original.getReconciledAt() == null,
				"Khoản thu này đã được đối chiếu.");

		LocalDateTime entryTime = original.getEntryAt();
		LocalDate month = entryTime == null
				? LocalDate.now(BUSINESS_ZONE).withDayOfMonth(1)
				: entryTime.toLocalDate().withDayOfMonth(1);
		List<TaxDeclaration> closed = em.createQuery(
				"SELECT t FROM TaxDeclaration t "
				+ "WHERE t.periodMonth = :periodMonth "
				+ "AND t.status = :filed",
				TaxDeclaration.class)
				.setParameter("periodMonth", month)
				.setParameter("filed", IConstants.TAX_FILED)
				.setMaxResults(1)
				.getResultList();
		check(closed.isEmpty(),
				"Không thể báo sai sót cho khoản thu thuộc tháng đã chốt kê khai ("
				+ month.getYear() + "-" + String.format("%02d",
						month.getMonthValue()) + ").");

		Booking booking = original.getBookingId() == null ? null
				: em.find(Booking.class, original.getBookingId());
		check(booking != null,
				"Không tìm thấy đơn đặt tour. Có thể dữ liệu đã bị xóa.");
		if (IConstants.BOOKING_CONFIRMED.equals(booking.getStatus())) {
			LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
			AuditLog warning = new AuditLog();
			warning.setUserId(accountantId);
			warning.setModuleName("FINANCE");
			warning.setActionName(IConstants.ACTION_UPDATE);
			warning.setRecordId(String.valueOf(entryId));
			warning.setOldData("{\"bookingStatus\":\"CONFIRMED\","
					+"\"reconciledAt\":null}");
			warning.setNewData("{\"warning\":\""
					+ jsonEscapeReason(reason.trim())
					+ "\",\"manualAdminActionRequired\":true}");
			warning.setCreatedAt(now);
			em.persist(warning);

			List<UserAccount> admins = em.createQuery(
					"SELECT u FROM UserAccount u "
					+ "WHERE u.roleName = :role "
					+ "AND u.status = :status",
					UserAccount.class)
					.setParameter("role", IConstants.ROLE_ADMIN)
					.setParameter("status", IConstants.USER_ACTIVE)
					.getResultList();
			for (UserAccount admin : admins) {
				Notification notification = new Notification();
				notification.setDepartureId(original.getDepartureId());
				notification.setUserId(admin.getUserId());
				notification.setSenderId(accountantId);
				notification.setNoticeType(
						BusinessRules.NOTICE_PAYMENT_RECONCILIATION);
				notification.setTitle("Sai sót thanh toán cần xử lý");
				notification.setContent("Đơn #" + booking.getBookingId()
						+ " đã được xác nhận, cần Quản trị viên xử lý "
						+ "trước khi bù trừ khoản thu "
						+ original.getReferenceCode() + ".");
				notification.setCreatedAt(now);
				em.persist(notification);
			}
			return null;
		}

		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		int reconciled = em.createQuery(
				"UPDATE CashEntry c SET c.reconciledAt = :now "
				+ "WHERE c.entryId = :entryId "
				+ "AND c.status = :paid "
				+ "AND c.reconciledAt IS NULL")
				.setParameter("now", now)
				.setParameter("entryId", entryId)
				.setParameter("paid", IConstants.CASH_STATUS_PAID)
				.executeUpdate();
		check(reconciled == 1,
				"Khoản thu này đã được đối chiếu.");
		original.setReconciledAt(now);

		String normalizedReason = reason.trim();
		CashEntry existingOffset = em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.entryType = :entryType "
				+ "AND c.direction = :direction "
				+ "AND c.status = :status "
				+ "AND c.note = :note",
				CashEntry.class)
				.setParameter("entryType", IConstants.ENTRY_OTHER)
				.setParameter("direction", IConstants.CASH_OUT)
				.setParameter("status", IConstants.CASH_STATUS_PAID)
				.setParameter("note", "Bù trừ dòng "
						+ original.getReferenceCode() + ": "
						+ normalizedReason)
				.setMaxResults(1)
				.getResultList()
				.stream().findFirst().orElse(null);
		if (existingOffset != null) {
			return existingOffset;
		}

		CashEntry offset = new CashEntry();
		offset.setDirection(IConstants.CASH_OUT);
		offset.setEntryType(IConstants.ENTRY_OTHER);
		offset.setStatus(IConstants.CASH_STATUS_PAID);
		offset.setAmount(original.getAmount() == null
				? BigDecimal.ZERO
				: original.getAmount());
		offset.setTaxRate(BigDecimal.ZERO);
		offset.setPayMethod(original.getPayMethod());
		offset.setReferenceCode("TV-OFFSET-" + entryId + "-"
				+ java.util.UUID.randomUUID().toString()
						.substring(0, 8).toUpperCase());
		offset.setBookingId(original.getBookingId());
		offset.setDepartureId(original.getDepartureId());
		offset.setCreatedBy(accountantId);
		offset.setNote("Bù trừ dòng " + original.getReferenceCode()
				+ ": " + normalizedReason);
		offset.setEntryAt(now);
		offset.setReconciledAt(now);
		em.persist(offset);
		em.flush();

		if (IConstants.BOOKING_HOLDING.equals(booking.getStatus())
				|| IConstants.BOOKING_PENDING.equals(booking.getStatus())) {
			String oldStatus = booking.getStatus();
			LocalDateTime holdUntil = booking.getHoldUntil();
			String targetStatus =
					holdUntil != null && holdUntil.isAfter(now)
							? IConstants.BOOKING_HOLDING
							: IConstants.BOOKING_EXPIRED;
			int bookingChanged = em.createQuery(
					"UPDATE Booking b SET b.status = :target, "
					+ "b.statusNote = :statusNote "
					+ "WHERE b.bookingId = :bookingId "
					+ "AND b.status = :oldStatus")
					.setParameter("target", targetStatus)
					.setParameter("statusNote",
							"Sai sót thanh toán đã được ghi nhận")
					.setParameter("bookingId", booking.getBookingId())
					.setParameter("oldStatus", oldStatus)
					.executeUpdate();
			check(bookingChanged == 1,
					"Dữ liệu vừa được người khác thay đổi. "
					+ "Vui lòng tải lại trang và thử lại.");
			booking.setStatus(targetStatus);
			booking.setStatusNote("Sai sót thanh toán đã được ghi nhận");
		} else if (IConstants.BOOKING_CANCELLED.equals(booking.getStatus())
				|| IConstants.BOOKING_EXPIRED.equals(booking.getStatus())
				|| IConstants.BOOKING_REJECTED.equals(booking.getStatus())) {
			// Không thay trạng thái đơn đã kết thúc.
		}

		if (original.getCreatedBy() != null) {
			Notification notification = new Notification();
			notification.setDepartureId(original.getDepartureId());
			notification.setUserId(original.getCreatedBy());
			notification.setSenderId(accountantId);
			notification.setNoticeType(
					BusinessRules.NOTICE_PAYMENT_RECONCILIATION);
			notification.setTitle("Khoản thu được báo sai sót");
			notification.setContent("Khoản thu "
					+ original.getReferenceCode()
					+ " đã được báo sai sót. Dòng bù trừ "
					+ offset.getReferenceCode() + ".");
			notification.setCreatedAt(now);
			em.persist(notification);
		}
		AuditLog originalAudit = new AuditLog();
		originalAudit.setUserId(accountantId);
		originalAudit.setModuleName("FINANCE");
		originalAudit.setActionName(IConstants.ACTION_UPDATE);
		originalAudit.setRecordId(String.valueOf(entryId));
		originalAudit.setOldData("{\"reconciledAt\":null,"
				+ "\"status\":\"PAID\"}");
		originalAudit.setNewData("{\"reconciledAt\":\"" + now
				+ "\",\"mistakeReason\":\""
				+ jsonEscapeReason(normalizedReason)
				+ "\",\"offsetReference\":\""
				+ jsonEscapeReason(offset.getReferenceCode())
				+ "\"}");
		originalAudit.setCreatedAt(now);
		em.persist(originalAudit);
		return offset;
	}

	@Override
	public List<CashEntry> findUnreconciledCash(Integer accountantId) {
		requireAccountantOrAdmin(accountantId);
		return em.createQuery(
				"SELECT c FROM CashEntry c "
				+ "WHERE c.status = :paid "
				+ "AND c.direction = :direction "
				+ "AND c.entryType = :entryType "
				+ "AND c.reconciledAt IS NULL "
				+ "ORDER BY c.entryAt DESC, c.entryId DESC",
				CashEntry.class)
				.setParameter("paid", IConstants.CASH_STATUS_PAID)
				.setParameter("direction", IConstants.CASH_IN)
				.setParameter("entryType", IConstants.ENTRY_BOOKING)
				.getResultList();
	}

	private void requireAccountantOrAdmin(Integer userId) {
		UserAccount user = userId == null
				? null : em.find(UserAccount.class, userId);
		check(user != null && IConstants.USER_ACTIVE.equals(user.getStatus())
				&& (IConstants.ROLE_ACCOUNTANT.equals(user.getRoleName())
				|| IConstants.ROLE_ADMIN.equals(user.getRoleName())),
				"Bạn không có quyền thực hiện thao tác này.");
	}

	private String jsonEscapeReason(String value) {
		if (value == null) {
			return "";
		}
		return value.replace("\\", "\\\\").replace("\"", "\\\"")
				.replace("\r", "\\r").replace("\n", "\\n");
	}

	private int findHeader(String[] headers, String name) {
		for (int i = 0; i < headers.length; i++) {
			if (name.equalsIgnoreCase(headers[i].trim()
					.replace("\uFEFF", ""))) {
				return i;
			}
		}
		return -1;
	}

	private String valueAt(String[] values, int index) {
		return index < 0 || index >= values.length ? ""
				: values[index].trim();
	}

	private String normalizeReference(String value) {
		return value == null ? ""
				: value.replace(" ", "")
						.replace("\u00A0", "")
						.trim()
						.toUpperCase(Locale.ROOT);
	}

	private String[] splitCsvLine(String line) {
		List<String> values = new ArrayList<>();
		StringBuilder current = new StringBuilder();
		boolean quote = false;
		for (int i = 0; i < line.length(); i++) {
			char ch = line.charAt(i);
			if (ch == '"') {
				quote = !quote;
			} else if (ch == ',' && !quote) {
				values.add(current.toString());
				current.setLength(0);
			} else {
				current.append(ch);
			}
		}
		values.add(current.toString());
		return values.toArray(new String[0]);
	}
}
