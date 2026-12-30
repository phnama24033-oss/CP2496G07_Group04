package com.antravel.finance.controller;

import com.antravel.common.BaseController;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.entity.CashEntry;
import com.antravel.entity.TaxRate;
import com.antravel.finance.service.CashService;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.IOException;
import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Named
@ViewScoped
public class LedgerController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");

	@EJB
	private CashService cashService;

	private List<CashEntry> entries = new ArrayList<>();
	private List<TaxRate> taxRates = new ArrayList<>();
	private LocalDate fromDate;
	private LocalDate toDate;
	private String directionFilter;
	private String entryTypeFilter;
	private String statusFilter;
	private String methodFilter;
	private Integer creatorFilter;
	private String reconciliationFilter;
	private String searchText;
	private CashEntry formEntry = new CashEntry();
	private CashEntry selectedEntry;
	private Integer selectedEntryId;
	private String offsetReason;
	private String pendingNote;

	public void loadLedger() {
		if (!IConstants.ROLE_ACCOUNTANT.equals(getCurrentRole())
				&& !IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
			addError("Bạn không có quyền thực hiện thao tác này.");
			return;
	 }
	 if (fromDate != null && toDate != null
				&& fromDate.isAfter(toDate)) {
			addError("Khoảng ngày không hợp lệ.");
			return;
	 }
	 try {
			LocalDateTime from = fromDate == null ? null
					: fromDate.atStartOfDay();
			LocalDateTime to = toDate == null ? null
					: toDate.plusDays(1).atStartOfDay();
			entries = cashService.findLedgerEntries(
					getCurrentUserId(), from, to);
			taxRates = cashService.findTaxRates(getCurrentUserId());
			if (formEntry.getEntryAt() == null) {
				formEntry.setEntryAt(LocalDateTime.now(BUSINESS_ZONE));
		 }
			if (formEntry.getTaxRate() == null) {
				formEntry.setTaxRate(BigDecimal.ZERO);
		 }
	 } catch (BusinessException e) {
			addError(e.getMessage());
			entries = new ArrayList<>();
	 }
	}

	public void resetForm() {
		formEntry = new CashEntry();
		formEntry.setDirection(IConstants.CASH_IN);
		formEntry.setEntryType(IConstants.ENTRY_OTHER);
		formEntry.setStatus(IConstants.CASH_STATUS_PAID);
		formEntry.setTaxRate(BigDecimal.ZERO);
		formEntry.setEntryAt(LocalDateTime.now(BUSINESS_ZONE));
	}

	public void openDetail(CashEntry entry) {
		selectedEntry = entry;
	}

	public void recordEntry() {
		try {
			CashEntry saved = cashService.recordLedgerEntry(
					getCurrentUserId(), formEntry);
			String kind = IConstants.CASH_IN.equals(saved.getDirection())
					? "thu" : "chi";
			addInfo("Đã ghi sổ khoản " + kind + " "
					+ formatMoney(saved.getAmount()) + ".");
			resetForm();
			loadLedger();
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public void openOffset(Integer entryId) {
		selectedEntryId = entryId;
		offsetReason = null;
	}
	public void createOffset() {
		try {
			CashEntry offset = cashService.createOffsetEntry(
					getCurrentUserId(), selectedEntryId, offsetReason);
			addInfo("Đã tạo dòng bù trừ " + offset.getReferenceCode() + ".");
			selectedEntryId = null;
			offsetReason = null;
			loadLedger();
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}
	public void openPendingEdit(Integer entryId) {
		selectedEntryId = entryId;
		pendingNote = null;
	}
	public void updatePendingNote() {
		try {
			cashService.updatePendingEntryNote(
					getCurrentUserId(), selectedEntryId, pendingNote);
			addInfo("Đã cập nhật ghi chú.");
			selectedEntryId = null;
			pendingNote = null;
			loadLedger();
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public List<CashEntry> getFilteredEntries() {
		List<CashEntry> result = new ArrayList<>();
		for (CashEntry entry : entries) {
			if (directionFilter != null && !directionFilter.isBlank()
					&& !directionFilter.equals(entry.getDirection())) continue;
			if (entryTypeFilter != null && !entryTypeFilter.isBlank()
					&& !entryTypeFilter.equals(entry.getEntryType())) continue;
			if (statusFilter != null && !statusFilter.isBlank()
					&& !statusFilter.equals(entry.getStatus())) continue;
			if (methodFilter != null && !methodFilter.isBlank()
					&& !methodFilter.equals(entry.getPayMethod())) continue;
			if (creatorFilter != null
					&& !creatorFilter.equals(entry.getCreatedBy())) continue;
			if ("YES".equals(reconciliationFilter)
					&& entry.getReconciledAt() == null) continue;
			if ("NO".equals(reconciliationFilter)
					&& entry.getReconciledAt() != null) continue;
			if (searchText != null && !searchText.trim().isEmpty()) {
				String text = searchText.trim().toLowerCase(Locale.ROOT);
				String combined = ((entry.getReferenceCode() == null ? ""
						: entry.getReferenceCode()) + " "
						+ (entry.getNote() == null ? "" : entry.getNote()))
						.toLowerCase(Locale.ROOT);
				if (!combined.contains(text)) continue;
			}
			result.add(entry);
	 }
	 return result;
	}

	public BigDecimal getTotalIn() {
		return total(getFilteredEntries(), IConstants.CASH_IN);
	}
	public BigDecimal getTotalOut() {
		return total(getFilteredEntries(), IConstants.CASH_OUT);
	}
	public BigDecimal getDifference() {
		return getTotalIn().subtract(getTotalOut())
				.setScale(0, RoundingMode.HALF_UP);
	}
	public BigDecimal getOutputTax() {
		BigDecimal tax = BigDecimal.ZERO;
		for (CashEntry entry : getFilteredEntries()) {
			if (!IConstants.CASH_STATUS_PAID.equals(entry.getStatus())
					|| !IConstants.ENTRY_BOOKING.equals(
							entry.getEntryType())
							&& !IConstants.ENTRY_REFUND.equals(
									entry.getEntryType())) {
				continue;
		 }
		 BigDecimal taxAmount = getEntryTaxAmount(entry);
		 if (IConstants.CASH_IN.equals(entry.getDirection())
					&& IConstants.ENTRY_BOOKING.equals(
							entry.getEntryType())) {
				tax = tax.add(taxAmount);
		 } else if (IConstants.CASH_OUT.equals(entry.getDirection())
					&& IConstants.ENTRY_REFUND.equals(
							entry.getEntryType())) {
				tax = tax.subtract(taxAmount);
		 }
	 }
	 return tax.setScale(0, RoundingMode.HALF_UP);
	}
	public BigDecimal getInputTax() {
		BigDecimal tax = BigDecimal.ZERO;
		for (CashEntry entry : getFilteredEntries()) {
			if (IConstants.CASH_STATUS_PAID.equals(entry.getStatus())
					&& IConstants.CASH_OUT.equals(entry.getDirection())
					&& (IConstants.ENTRY_PARTNER.equals(entry.getEntryType())
							|| IConstants.ENTRY_EVENT.equals(
									entry.getEntryType())
							|| IConstants.ENTRY_OTHER.equals(
									entry.getEntryType()))) {
				tax = tax.add(getEntryTaxAmount(entry));
			}
		}
		return tax.setScale(0, RoundingMode.HALF_UP);
	}
	public BigDecimal getPayableTax() {
		return getOutputTax().subtract(getInputTax())
				.setScale(0, RoundingMode.HALF_UP);
	}
	private BigDecimal total(List<CashEntry> source, String direction) {
		BigDecimal sum = BigDecimal.ZERO;
		for (CashEntry entry : source) {
			if (IConstants.CASH_STATUS_PAID.equals(entry.getStatus())
					&& direction.equals(entry.getDirection())
					&& entry.getAmount() != null) {
				sum = sum.add(entry.getAmount());
		 }
	 }
	 return sum.setScale(0, RoundingMode.HALF_UP);
	}
	public BigDecimal getTaxAmountPreview() {
		if (formEntry.getAmount() == null
				|| formEntry.getTaxRate() == null
				|| formEntry.getTaxRate().signum() <= 0) {
			return BigDecimal.ZERO;
	 }
	 return formEntry.getAmount()
				.multiply(formEntry.getTaxRate())
				.divide(BigDecimal.valueOf(100).add(
						formEntry.getTaxRate()), 0,
						RoundingMode.HALF_UP);
	}

	public BigDecimal getEntryTaxAmount(CashEntry entry) {
		if (entry == null) {
			return BigDecimal.ZERO;
		}
		if (entry.getTaxAmount() != null) {
			return entry.getTaxAmount();
		}
		if (entry.getAmount() == null || entry.getTaxRate() == null
				|| entry.getTaxRate().signum() <= 0) {
			return BigDecimal.ZERO;
		}
		return entry.getAmount().multiply(entry.getTaxRate())
				.divide(BigDecimal.valueOf(100).add(entry.getTaxRate()),
						0, RoundingMode.HALF_UP);
	}

	public void exportLedger() {
		List<CashEntry> source = getFilteredEntries();
		if (source.isEmpty()) {
			addError("Không có dữ liệu để xuất.");
			return;
	 }
	 StringBuilder csv = new StringBuilder("\uFEFF")
				.append("Mã giao dịch,Mã tham chiếu,Đơn,Chuyến,Công nợ,"
						+ "Kỳ thuế,Sự kiện,"
						+ "Hướng,Loại,Số tiền,Thuế suất,Tiền thuế,"
						+ "Phương thức,Trạng thái,Người nhận,Người tạo,Ngày giờ,"
						+ "Đối chiếu,Ghi chú\r\n");
	 for (CashEntry entry : source) {
			csv.append(csvField(entry.getEntryId()))
					.append(',').append(csvField(entry.getReferenceCode()))
					.append(',').append(csvField(entry.getBookingId()))
					.append(',').append(csvField(entry.getDepartureId()))
					.append(',').append(csvField(entry.getDebtId()))
					.append(',').append(csvField(entry.getTaxDeclarationId()))
					.append(',').append(csvField(entry.getEventId()))
					.append(',').append(csvField(entry.getDirection()))
					.append(',').append(csvField(entry.getEntryType()))
					.append(',').append(csvField(entry.getAmount()))
					.append(',').append(csvField(entry.getTaxRate() == null
							? "0" : entry.getTaxRate().toPlainString()))
					.append(',').append(csvField(getEntryTaxAmount(entry)))
					.append(',').append(csvField(entry.getPayMethod()))
					.append(',').append(csvField(entry.getStatus()))
					.append(',').append(csvField(entry.getPayeeId()))
					.append(',').append(csvField(entry.getCreatedBy()))
					.append(',').append(csvField(formatDateTime(entry.getEntryAt())))
					.append(',').append(csvField(entry.getReconciledAt() == null
							? "Chưa" : "Đã"))
					.append(',').append(csvField(entry.getNote()))
					.append("\r\n");
	 }
	 try {
			FacesContext context = FacesContext.getCurrentInstance();
			context.getExternalContext().responseReset();
			context.getExternalContext().setResponseContentType("text/csv");
			context.getExternalContext().setResponseHeader(
					"Content-Disposition",
					"attachment; filename=\"SoThuChi.csv\"");
			byte[] content = csv.toString().getBytes(StandardCharsets.UTF_8);
			context.getExternalContext().setResponseContentLength(content.length);
			context.getExternalContext().getResponseOutputStream().write(content);
			context.responseComplete();
	 } catch (IOException e) {
			addError("Không thể xuất sổ thu chi.");
	 }
	}
	private String csvField(Object value) {
		String text = value == null ? "" : String.valueOf(value);
		return "\"" + text.replace("\"", "\"\"") + "\"";
	}
	public String formatMoney(BigDecimal amount) {
		NumberFormat formatter =
				NumberFormat.getInstance(new Locale("vi", "VN"));
		formatter.setMaximumFractionDigits(0);
		formatter.setMinimumFractionDigits(0);
		return formatter.format(amount == null ? BigDecimal.ZERO : amount)
				+ " ₫";
	}
	public String formatDateTime(LocalDateTime value) {
		return value == null ? "" : value.format(
				DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
	}
	public String getDirectionLabel(String value) {
		return IConstants.CASH_IN.equals(value) ? "Thu" : "Chi";
	}

	public CashEntry getFormEntry() { return formEntry; }
	public void setFormEntry(CashEntry value) { formEntry = value; }
	public CashEntry getSelectedEntry() { return selectedEntry; }
	public List<TaxRate> getTaxRates() { return taxRates; }
	public LocalDate getFromDate() { return fromDate; }
	public void setFromDate(LocalDate value) { fromDate = value; }
	public LocalDate getToDate() { return toDate; }
	public void setToDate(LocalDate value) { toDate = value; }
	public String getDirectionFilter() { return directionFilter; }
	public void setDirectionFilter(String value) { directionFilter = value; }
	public String getEntryTypeFilter() { return entryTypeFilter; }
	public void setEntryTypeFilter(String value) { entryTypeFilter = value; }
	public String getStatusFilter() { return statusFilter; }
	public void setStatusFilter(String value) { statusFilter = value; }
	public String getMethodFilter() { return methodFilter; }
	public void setMethodFilter(String value) { methodFilter = value; }
	public Integer getCreatorFilter() { return creatorFilter; }
	public void setCreatorFilter(Integer value) { creatorFilter = value; }
	public String getReconciliationFilter() { return reconciliationFilter; }
	public void setReconciliationFilter(String value) { reconciliationFilter = value; }
	public String getSearchText() { return searchText; }
	public void setSearchText(String value) { searchText = value; }
	public String getOffsetReason() { return offsetReason; }
	public void setOffsetReason(String value) { offsetReason = value; }
	public String getPendingNote() { return pendingNote; }
	public void setPendingNote(String value) { pendingNote = value; }
}
