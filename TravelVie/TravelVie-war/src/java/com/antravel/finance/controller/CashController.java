//--------------------------- MAIN ---------------------------//
//  Filename	:	CashController.java
//  Purpose		:	Backing bean cua thanh toán, hoàn tiền, sổ thu
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.finance.controller;

import com.antravel.common.BaseController;
import com.antravel.common.BusinessException;
import com.antravel.common.BusinessRules;
import com.antravel.common.IConstants;
import com.antravel.entity.CashEntry;
import com.antravel.finance.service.CashService;
import com.antravel.finance.service.ReconciliationService;
import com.antravel.finance.service.ReconciliationView;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.primefaces.model.file.UploadedFile;

/**
 * Backing bean: Thanh toán, hoàn tiền, sổ thu chi.
 * @author Project Team
 */
@Named
@ViewScoped
public class CashController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private CashService cashService;

	@EJB
	private ReconciliationService reconciliationService;

	private List<CashEntry> unreconciledIncome = new ArrayList<>();
	private ReconciliationView.ReconciliationResult statementResult;
	private List<ReconciliationView.StatementLine> statementPreview =
			new ArrayList<>();
	private Set<Integer> selectedMatchedIds = new LinkedHashSet<>();
	private Set<Integer> selectedCashIds = new LinkedHashSet<>();
	private BigDecimal actualCashAmount = BigDecimal.ZERO;
	private LocalDate reconciliationFromDate;
	private LocalDate reconciliationToDate;
	private List<CashEntry> unreconciledCash = new ArrayList<>();
	private Set<Integer> selectedPostCheckIds = new LinkedHashSet<>();
	private String postCheckNote;
	private Integer mistakeEntryId;
	private String mistakeReason;
	private Integer postCheckRecorderId;
	private String postCheckMethod;
	private LocalDate postCheckFromDate;
	private LocalDate postCheckToDate;


	// Constructors -------------------------------------------------

	public CashController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------

	public String loadUnreconciledIncome() {
		if (!IConstants.ROLE_ACCOUNTANT.equals(getCurrentRole())
				&& !IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
			addError("Bạn không có quyền thực hiện thao tác này.");
			return null;
		}
		if (postCheckFromDate != null
				&& postCheckToDate != null
				&& postCheckFromDate.isAfter(postCheckToDate)) {
			addError("Khoảng ngày không hợp lệ: ngày bắt đầu phải trước ngày kết thúc.");
			return null;
		}
		try {
			unreconciledIncome = cashService.findUnreconciledIncome(
					getCurrentUserId());
			loadUnreconciledCash();
		} catch (BusinessException e) {
			addError(e.getMessage());
			unreconciledIncome = new ArrayList<>();
		}
		return null;
	}

	public void loadUnreconciledCash() {
		if (!IConstants.ROLE_ACCOUNTANT.equals(getCurrentRole())
				&& !IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
			return;
		}
		try {
			unreconciledCash =
					reconciliationService.findUnreconciledCash(
							getCurrentUserId());
		} catch (BusinessException e) {
			addError(e.getMessage());
			unreconciledCash = new ArrayList<>();
		}
	}

	public void handleStatementUpload(UploadedFile file) {
		if (file == null) {
			addError("Vui lòng chọn file sao kê (.csv).");
			return;
		}
		try {
			statementResult = reconciliationService.parseStatement(
					getCurrentUserId(), file.getContent(),
					file.getFileName());
			statementPreview = statementResult.getPreviewLines();
		} catch (BusinessException e) {
			statementPreview = new ArrayList<>();
			addError(e.getMessage());
		} catch (Exception e) {
			statementPreview = new ArrayList<>();
			addError("Không thể đọc file sao kê. Vui lòng thử lại.");
		}
	}

	public void matchStatement() {
		if (statementPreview.isEmpty()) {
			addError("Vui lòng chọn file sao kê (.csv).");
			return;
		}
		try {
			statementResult = reconciliationService.match(
					getCurrentUserId(), statementPreview,
					reconciliationFromDate, reconciliationToDate);
			selectedMatchedIds.clear();
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	public void toggleMatched(Integer entryId) {
		if (entryId == null) {
			return;
		}
		if (selectedMatchedIds.contains(entryId)) {
			selectedMatchedIds.remove(entryId);
		} else {
			selectedMatchedIds.add(entryId);
		}
	}

	public void selectAllMatched() {
		selectedMatchedIds.clear();
		if (statementResult != null) {
			for (ReconciliationView.MatchedLine line
					: statementResult.getMatched()) {
				if (line.getCashEntry() != null) {
					selectedMatchedIds.add(
							line.getCashEntry().getEntryId());
				}
			}
		}
	}

	public void confirmMatched() {
		if (selectedMatchedIds.isEmpty()) {
			addError("Chưa chọn dòng nào để xác nhận.");
			return;
		}
		try {
			int count = reconciliationService.confirmMatched(
					getCurrentUserId(),
					new ArrayList<>(selectedMatchedIds));
			selectedMatchedIds.clear();
			statementPreview = new ArrayList<>();
			statementResult = null;
			loadUnreconciledCash();
			addInfo("Đã xác nhận đối chiếu " + count
					+ " giao dịch.");
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	public void toggleCashEntry(Integer entryId) {
		if (entryId == null) {
			return;
		}
		if (selectedCashIds.contains(entryId)) {
			selectedCashIds.remove(entryId);
		} else {
			selectedCashIds.add(entryId);
		}
	}

	public void togglePostCheckEntry(Integer entryId) {
		if (entryId == null) {
			return;
		}
		if (selectedPostCheckIds.contains(entryId)) {
			selectedPostCheckIds.remove(entryId);
		} else {
			selectedPostCheckIds.add(entryId);
		}
	}

	public void confirmPostCheckedEntries() {
		if (selectedPostCheckIds.isEmpty()) {
			addError("Chưa chọn dòng nào để xác nhận.");
			return;
		}
		int confirmed = 0;
		for (Integer entryId : new ArrayList<>(selectedPostCheckIds)) {
			try {
				confirmed += reconciliationService.confirmEntry(
						getCurrentUserId(), entryId, postCheckNote);
			} catch (BusinessException e) {
				addError(e.getMessage());
			}
		}
		selectedPostCheckIds.clear();
		postCheckNote = null;
		loadUnreconciledIncome();
		if (confirmed > 0) {
			addInfo("Đã xác nhận " + confirmed + " khoản thu.");
		}
	}

	public void openMistakeDialog(Integer entryId) {
		mistakeEntryId = entryId;
		mistakeReason = null;
	}

	public void reportMistake() {
		if (mistakeEntryId == null) {
			return;
		}
		try {
			CashEntry offset = reconciliationService.reportMistake(
					getCurrentUserId(), mistakeEntryId, mistakeReason);
			if (offset == null) {
				CashEntry original = unreconciledIncome.stream()
						.filter(entry -> mistakeEntryId.equals(entry.getEntryId()))
						.findFirst().orElse(null);
				if (original != null) {
					addError("Đơn #" + original.getBookingId()
							+ " đã được xác nhận, cần Quản trị viên xử lý "
							+ "trước khi bù trừ.");
				} else {
					addError("Đơn đã được xác nhận, cần Quản trị viên xử lý "
							+ "trước khi bù trừ.");
				}
				mistakeEntryId = null;
				mistakeReason = null;
				loadUnreconciledIncome();
				return;
			}
			String offsetCode = offset.getReferenceCode();
			mistakeEntryId = null;
			mistakeReason = null;
			loadUnreconciledIncome();
			addInfo("Đã ghi nhận sai sót và tạo dòng bù trừ "
					+ offsetCode + ".");
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	public void confirmCashReconciliation() {
		if (selectedCashIds.isEmpty()) {
			addError("Chưa chọn dòng nào để xác nhận.");
			return;
		}
		if (getCashDifference().compareTo(BigDecimal.ZERO) != 0) {
			addError("Số tiền thực nhận chưa khớp số tiền trên hệ thống.");
			return;
		}
		try {
			int count = reconciliationService.reconcileCashEntries(
					getCurrentUserId(),
					new ArrayList<>(selectedCashIds));
			selectedCashIds.clear();
			loadUnreconciledCash();
			addInfo("Đã xác nhận đối chiếu " + count
					+ " giao dịch.");
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	public BigDecimal getSelectedCashSystemTotal() {
		BigDecimal total = BigDecimal.ZERO;
		for (CashEntry entry : unreconciledCash) {
			if (selectedCashIds.contains(entry.getEntryId())
					&& entry.getAmount() != null) {
				total = total.add(entry.getAmount());
			}
		}
		return total.setScale(0,
				java.math.RoundingMode.HALF_UP);
	}

	public BigDecimal getCashDifference() {
		BigDecimal actual = actualCashAmount == null
				? BigDecimal.ZERO : actualCashAmount;
		return actual.subtract(getSelectedCashSystemTotal())
				.setScale(0, java.math.RoundingMode.HALF_UP);
	}

	public void exportMismatchGroups() {
		if (statementResult == null) {
			addError("Không có dữ liệu để xuất.");
			return;
		}
		StringBuilder csv = new StringBuilder(
				"Nhóm,Mã giao dịch,Số tiền sao kê,Số tiền hệ thống,Chênh lệch\r\n");
		for (ReconciliationView.MatchedLine line
				: statementResult.getAmountMismatch()) {
			csv.append(csvField("Lệch số tiền"))
					.append(',').append(csvField(
							line.getStatementLine().getReferenceCode()))
					.append(',').append(csvField(
							formatMoney(line.getStatementLine().getAmount())))
					.append(',').append(csvField(
							formatMoney(line.getSystemAmount())))
					.append(',').append(csvField(
							formatMoney(line.getDifference())))
					.append("\r\n");
		}
		for (ReconciliationView.StatementLine line
				: statementResult.getMissingInSystem()) {
			csv.append(csvField("Có trong sao kê nhưng không có hệ thống"))
					.append(',').append(csvField(line.getReferenceCode()))
					.append(',').append(csvField(formatMoney(line.getAmount())))
					.append(",,\r\n");
		}
		for (CashEntry entry : statementResult.getMissingInStatement()) {
			csv.append(csvField("Có trong hệ thống nhưng không có sao kê"))
					.append(',').append(csvField(entry.getReferenceCode()))
					.append(",,").append(csvField(formatMoney(entry.getAmount())))
					.append("\r\n");
		}
		jakarta.faces.context.FacesContext context =
				jakarta.faces.context.FacesContext.getCurrentInstance();
		context.getExternalContext().responseReset();
		context.getExternalContext().setResponseContentType("text/csv");
		context.getExternalContext().setResponseHeader(
				"Content-Disposition",
				"attachment; filename=\"SaoKeLech.xls\"");
		try {
			byte[] content = csv.toString().getBytes(
					java.nio.charset.StandardCharsets.UTF_8);
			context.getExternalContext().setResponseContentLength(
					content.length);
			context.getExternalContext().getResponseOutputStream()
					.write(content);
			context.responseComplete();
		} catch (java.io.IOException e) {
			addError("Không thể xuất danh sách.");
		}
	}

	private String csvField(String value) {
		String safe = value == null ? "" : value;
		return "\"" + safe.replace("\"", "\"\"") + "\"";
	}

	public void downloadStatementTemplate() {
		String csv = "referenceCode,amount,date\r\n"
				+ "TV-1-20261216-ABCD,100000,16/12/2026\r\n";
		jakarta.faces.context.FacesContext context =
				jakarta.faces.context.FacesContext.getCurrentInstance();
		context.getExternalContext().responseReset();
		context.getExternalContext().setResponseContentType("text/csv");
		context.getExternalContext().setResponseHeader(
				"Content-Disposition",
				"attachment; filename=\"SaoKeMau.csv\"");
		try {
			byte[] content = csv.getBytes(
					java.nio.charset.StandardCharsets.UTF_8);
			context.getExternalContext().setResponseContentLength(
					content.length);
			context.getExternalContext().getResponseOutputStream()
					.write(content);
			context.responseComplete();
		} catch (java.io.IOException ignored) {
			addError("Không thể tải file mẫu.");
		}
	}

	public String getMethodLabel(String payMethod) {
		if (BusinessRules.PAYMENT_METHOD_CASH.equals(payMethod)) {
			return "Tiền mặt";
		}
		if (BusinessRules.PAYMENT_METHOD_BANK_TRANSFER.equals(payMethod)) {
			return "Chuyển khoản";
		}
		return payMethod == null ? "" : payMethod;
	}

	public String formatMoney(BigDecimal amount) {
		NumberFormat formatter = NumberFormat.getNumberInstance(
				Locale.forLanguageTag("vi-VN"));
		formatter.setMaximumFractionDigits(0);
		formatter.setMinimumFractionDigits(0);
		return formatter.format(amount == null ? BigDecimal.ZERO : amount)
				+ " ₫";
	}

	public String formatDateTime(LocalDateTime value) {
		return value == null ? "" : value.format(
				DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
	}

	// Methods ---------------------------------------------------

	public List<CashEntry> getUnreconciledIncome() {
		List<CashEntry> filtered = new ArrayList<>();
		for (CashEntry entry : unreconciledIncome) {
			if (postCheckRecorderId != null
					&& !postCheckRecorderId.equals(entry.getCreatedBy())) {
				continue;
			}
			if (postCheckMethod != null
					&& !postCheckMethod.isBlank()
					&& !postCheckMethod.equals(entry.getPayMethod())) {
				continue;
			}
			if (postCheckFromDate != null
					&& (entry.getEntryAt() == null
					|| entry.getEntryAt().toLocalDate()
							.isBefore(postCheckFromDate))) {
				continue;
			}
			if (postCheckToDate != null
					&& (entry.getEntryAt() == null
					|| entry.getEntryAt().toLocalDate()
							.isAfter(postCheckToDate))) {
				continue;
			}
			filtered.add(entry);
		}
		return filtered;
	}

	public ReconciliationView.ReconciliationResult getStatementResult() {
		return statementResult;
	}
	public List<ReconciliationView.StatementLine> getStatementPreview() {
		return statementPreview;
	}
	public List<CashEntry> getUnreconciledCash() {
		return unreconciledCash;
	}
	public Set<Integer> getSelectedMatchedIds() { return selectedMatchedIds; }
	public Set<Integer> getSelectedCashIds() { return selectedCashIds; }
	public Set<Integer> getSelectedPostCheckIds() {
		return selectedPostCheckIds;
	}
	public String getPostCheckNote() { return postCheckNote; }
	public void setPostCheckNote(String value) { postCheckNote = value; }
	public String getMistakeReason() { return mistakeReason; }
	public void setMistakeReason(String value) { mistakeReason = value; }
	public BigDecimal getActualCashAmount() { return actualCashAmount; }
	public void setActualCashAmount(BigDecimal value) {
		actualCashAmount = value;
	}
	public LocalDate getReconciliationFromDate() {
		return reconciliationFromDate;
	}
	public void setReconciliationFromDate(LocalDate value) {
		reconciliationFromDate = value;
	}
	public LocalDate getReconciliationToDate() {
		return reconciliationToDate;
	}
	public void setReconciliationToDate(LocalDate value) {
		reconciliationToDate = value;
	}
	public Integer getPostCheckRecorderId() { return postCheckRecorderId; }
	public void setPostCheckRecorderId(Integer value) {
		postCheckRecorderId = value;
	}
	public String getPostCheckMethod() { return postCheckMethod; }
	public void setPostCheckMethod(String value) { postCheckMethod = value; }
	public LocalDate getPostCheckFromDate() { return postCheckFromDate; }
	public void setPostCheckFromDate(LocalDate value) {
		postCheckFromDate = value;
	}
	public LocalDate getPostCheckToDate() { return postCheckToDate; }
	public void setPostCheckToDate(LocalDate value) {
		postCheckToDate = value;
	}
	public long getPostCheckAgeDays(CashEntry entry) {
		if (entry == null || entry.getEntryAt() == null) {
			return 0;
		}
		LocalDate now = LocalDate.now(
				java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
		return java.time.temporal.ChronoUnit.DAYS.between(
				entry.getEntryAt().toLocalDate(), now);
	}
	public boolean isPostCheckOverdue(CashEntry entry) {
		return getPostCheckAgeDays(entry)
				>= BusinessRules.UNRECONCILED_WARN_DAYS;
	}
	public boolean isPostCheckSelected(Integer entryId) {
		return entryId != null
				&& selectedPostCheckIds.contains(entryId);
	}
	public List<PostCheckStat> getPostCheckStats() {
		Map<Integer, Integer> counts = new LinkedHashMap<>();
		for (CashEntry entry : getUnreconciledIncome()) {
			Integer recorderId = entry.getCreatedBy();
			counts.put(recorderId,
					counts.getOrDefault(recorderId, 0) + 1);
		}
		List<PostCheckStat> stats = new ArrayList<>();
		for (Map.Entry<Integer, Integer> item : counts.entrySet()) {
			stats.add(new PostCheckStat(
					item.getKey() == null ? "-" : "#" + item.getKey(),
					item.getValue()));
		}
		return stats;
	}

	public static final class PostCheckStat implements Serializable {
		private static final long serialVersionUID = 1L;
		private final String recorderLabel;
		private final int count;

		public PostCheckStat(String recorderLabel, int count) {
			this.recorderLabel = recorderLabel;
			this.count = count;
		}

		public String getRecorderLabel() { return recorderLabel; }
		public int getCount() { return count; }
	}
	public void exportPostCheckEntries() {
		List<CashEntry> entries = getUnreconciledIncome();
		if (entries.isEmpty()) {
			addError("Không có dữ liệu để xuất.");
			return;
		}
		StringBuilder csv = new StringBuilder(
				"Mã giao dịch,Mã đơn,Số tiền,Phương thức,Người ghi nhận,"
				+ "Thời điểm,Tuổi (ngày)\r\n");
		for (CashEntry entry : entries) {
			csv.append(csvField(entry.getReferenceCode()))
					.append(',').append(csvField(
							String.valueOf(entry.getBookingId())))
					.append(',').append(csvField(formatMoney(entry.getAmount())))
					.append(',').append(csvField(
							getMethodLabel(entry.getPayMethod())))
					.append(',').append(csvField(
							String.valueOf(entry.getCreatedBy())))
					.append(',').append(csvField(
							formatDateTime(entry.getEntryAt())))
					.append(',').append(csvField(
							String.valueOf(getPostCheckAgeDays(entry))))
					.append("\r\n");
		}
		jakarta.faces.context.FacesContext context =
				jakarta.faces.context.FacesContext.getCurrentInstance();
		context.getExternalContext().responseReset();
		context.getExternalContext().setResponseContentType("text/csv");
		context.getExternalContext().setResponseHeader(
				"Content-Disposition",
				"attachment; filename=\"KhoanThuChuaXacNhan.xls\"");
		try {
			byte[] content = csv.toString().getBytes(
					java.nio.charset.StandardCharsets.UTF_8);
			context.getExternalContext().setResponseContentLength(
					content.length);
			context.getExternalContext().getResponseOutputStream()
					.write(content);
			context.responseComplete();
		} catch (java.io.IOException e) {
			addError("Không thể xuất danh sách.");
		}
	}

	// Getters and Setters ----------------------------------------

}
