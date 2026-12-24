//--------------------------- MAIN ---------------------------//
//  Filename	:	DebtController.java
//  Purpose		:	Backing bean cua công nợ đối tác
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
import com.antravel.common.IConstants;
import com.antravel.entity.Departure;
import com.antravel.entity.DmPartner;
import com.antravel.entity.PartnerDebt;
import com.antravel.entity.CashEntry;
import com.antravel.finance.service.DebtService;
import com.antravel.finance.service.DebtView;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Backing bean: Công nợ đối tác.
 * @author Project Team
 */
@Named
@ViewScoped
public class DebtController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private DebtService debtService;
	private List<DebtView.DebtRow> rows = new ArrayList<>();
	private List<DmPartner> partners = new ArrayList<>();
	private List<Departure> finishedDepartures = new ArrayList<>();
	private Integer partnerFilter;
	private String typeFilter;
	private String statusFilter;
	private LocalDate dueFrom;
	private LocalDate dueTo;
	private PartnerDebt formDebt = new PartnerDebt();
	private Integer activeDebtId;
	private BigDecimal payAmount;
	private String payMethod = "BANK_TRANSFER";
	private String payReference;
	private BigDecimal inputTaxRate = BigDecimal.ZERO;
	private LocalDateTime paidAt = LocalDateTime.now(
			ZoneId.of("Asia/Ho_Chi_Minh"));
	private List<CashEntry> history = new ArrayList<>();
	private Integer vegetarianCount = 0;

	public void loadDebts() {
		try {
			rows = debtService.findDebtRows(getCurrentUserId());
			partners = debtService.findPartners(getCurrentUserId());
			finishedDepartures = debtService.findFinishedDepartures(
					getCurrentUserId());
	 } catch (BusinessException e) {
			addError(e.getMessage());
			rows = new ArrayList<>();
	 }
	}

	public void resetForm() {
		formDebt = new PartnerDebt();
		formDebt.setAmount(BigDecimal.ZERO);
	}

	public void saveDebt() {
		try {
			PartnerDebt saved = debtService.saveDebt(
					getCurrentUserId(), formDebt);
			addInfo("Đã lưu công nợ #" + saved.getDebtId() + ".");
			loadDebts();
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public void openSuggestion() {
		resetForm();
	}

	public void suggestInsurance() {
		try {
			if (formDebt.getDepartureId() == null
					|| formDebt.getPartnerId() == null) {
				addError("Vui lòng chọn chuyến và đối tác.");
				return;
		 }
		 BigDecimal amount = debtService.suggestInsuranceDebt(
					formDebt.getDepartureId(), formDebt.getPartnerId());
			formDebt.setAmount(amount);
			setDefaultDueDate();
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public void suggestRestaurant() {
		try {
			if (formDebt.getDepartureId() == null
					|| formDebt.getPartnerId() == null) {
				addError("Vui lòng chọn chuyến và đối tác.");
				return;
		 }
		 BigDecimal amount = debtService.suggestRestaurantDebt(
					formDebt.getDepartureId(), formDebt.getPartnerId(),
					vegetarianCount);
			formDebt.setAmount(amount);
			setDefaultDueDate();
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}

	private void setDefaultDueDate() {
		for (Departure departure : finishedDepartures) {
			if (formDebt.getDepartureId().equals(
					departure.getDepartureId())) {
				LocalDate end = departure.getEndAt() == null
						? null : departure.getEndAt().toLocalDate();
				formDebt.setDueDate(end == null ? null
						: end.plusDays(com.antravel.common.BusinessRules.DEBT_DUE_DAYS));
				break;
		 }
	 }
	}

	public void openPayment(Integer debtId) {
		activeDebtId = debtId;
		payAmount = null;
		payReference = null;
		payMethod = "BANK_TRANSFER";
		inputTaxRate = BigDecimal.ZERO;
		paidAt = LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"));
		history = debtService.findPaymentHistory(
				getCurrentUserId(), debtId);
	}

	public void openHistory(Integer debtId) {
		activeDebtId = debtId;
		history = debtService.findPaymentHistory(
				getCurrentUserId(), debtId);
	}

	public void payDebt() {
		try {
			CashEntry payment = debtService.payDebt(
					getCurrentUserId(), activeDebtId, payAmount,
					payMethod, payReference, inputTaxRate, paidAt);
			PartnerDebt debt = emFindDebt(activeDebtId);
			BigDecimal remaining = debt == null ? BigDecimal.ZERO
					: remaining(debt);
			addInfo("Đã ghi nhận thanh toán "
					+ formatMoney(payment.getAmount())
					+ " cho công nợ #" + activeDebtId
					+ ". Còn lại " + formatMoney(remaining) + ".");
			loadDebts();
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public List<DebtView.DebtRow> getFilteredRows() {
		List<DebtView.DebtRow> result = new ArrayList<>();
		for (DebtView.DebtRow row : rows) {
			if (partnerFilter != null
					&& !partnerFilter.equals(row.getDebt().getPartnerId())) continue;
			if (typeFilter != null && !typeFilter.isBlank()
					&& !typeFilter.equals(row.getPartnerType())) continue;
			if (statusFilter != null && !statusFilter.isBlank()
					&& !statusFilter.equals(row.getStatus())) continue;
			LocalDate due = row.getDebt().getDueDate();
			if (dueFrom != null && (due == null || due.isBefore(dueFrom))) continue;
			if (dueTo != null && (due == null || due.isAfter(dueTo))) continue;
			result.add(row);
	 }
	 return result;
	}
	public BigDecimal getTotalRemaining() {
		BigDecimal sum = BigDecimal.ZERO;
		for (DebtView.DebtRow row : getFilteredRows()) {
			sum = sum.add(row.getRemainingAmount());
	 }
	 return sum;
	}
	public BigDecimal getTotalOverdue() {
		BigDecimal sum = BigDecimal.ZERO;
		for (DebtView.DebtRow row : getFilteredRows()) {
			if ("Quá hạn".equals(row.getStatus())) {
				sum = sum.add(row.getRemainingAmount());
		 }
	 }
	 return sum;
	}

	private PartnerDebt emFindDebt(Integer debtId) {
		if (debtId == null) return null;
		for (DebtView.DebtRow row : rows) {
			if (debtId.equals(row.getDebt().getDebtId())) {
				return row.getDebt();
		 }
	 }
	 return null;
	}
	private BigDecimal remaining(PartnerDebt debt) {
		for (DebtView.DebtRow row : rows) {
			if (row.getDebt().getDebtId().equals(debt.getDebtId())) {
				return row.getRemainingAmount();
		 }
	 }
	 return debt.getAmount();
	}

	public void exportDebts() {
		List<DebtView.DebtRow> source = getFilteredRows();
		if (source.isEmpty()) {
			addError("Không có dữ liệu để xuất.");
			return;
	 }
	 StringBuilder csv = new StringBuilder(
			 "Công nợ,Đối tác,Loại,Chuyến/Sự kiện,Số tiền,Đã trả,Còn lại,Hạn,Trạng thái\r\n");
	 for (DebtView.DebtRow row : source) {
			csv.append(row.getDebt().getDebtId())
					.append(',').append(csvField(row.getPartnerName()))
					.append(',').append(csvField(row.getPartnerType()))
					.append(',').append(csvField(
							row.getDepartureName().equals("-")
									? row.getEventName()
									: row.getDepartureName()))
					.append(',').append(csvField(formatMoney(row.getDebt().getAmount())))
					.append(',').append(csvField(formatMoney(row.getPaidAmount())))
					.append(',').append(csvField(formatMoney(row.getRemainingAmount())))
					.append(',').append(csvField(formatDate(row.getDebt().getDueDate())))
					.append(',').append(csvField(row.getStatus()))
					.append("\r\n");
	 }
	 try {
			jakarta.faces.context.FacesContext context =
					jakarta.faces.context.FacesContext.getCurrentInstance();
			context.getExternalContext().responseReset();
			context.getExternalContext().setResponseContentType("text/csv");
			context.getExternalContext().setResponseHeader(
					"Content-Disposition",
					"attachment; filename=\"CongNoDoiTac.csv\"");
			byte[] content = csv.toString().getBytes(
					java.nio.charset.StandardCharsets.UTF_8);
			context.getExternalContext().setResponseContentLength(content.length);
			context.getExternalContext().getResponseOutputStream().write(content);
			context.responseComplete();
	 } catch (java.io.IOException e) {
			addError("Không thể xuất bảng công nợ.");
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
	public String formatDate(LocalDate value) {
		return value == null ? "" : value.format(
				DateTimeFormatter.ofPattern("dd/MM/yyyy"));
	}
	public String formatDateTime(LocalDateTime value) {
		return value == null ? "" : value.format(
				DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
	}

	public List<DmPartner> getPartners() { return partners; }
	public List<Departure> getFinishedDepartures() { return finishedDepartures; }
	public Integer getPartnerFilter() { return partnerFilter; }
	public void setPartnerFilter(Integer value) { partnerFilter = value; }
	public String getTypeFilter() { return typeFilter; }
	public void setTypeFilter(String value) { typeFilter = value; }
	public String getStatusFilter() { return statusFilter; }
	public void setStatusFilter(String value) { statusFilter = value; }
	public LocalDate getDueFrom() { return dueFrom; }
	public void setDueFrom(LocalDate value) { dueFrom = value; }
	public LocalDate getDueTo() { return dueTo; }
	public void setDueTo(LocalDate value) { dueTo = value; }
	public PartnerDebt getFormDebt() { return formDebt; }
	public void setFormDebt(PartnerDebt value) { formDebt = value; }
	public BigDecimal getPayAmount() { return payAmount; }
	public void setPayAmount(BigDecimal value) { payAmount = value; }
	public String getPayMethod() { return payMethod; }
	public void setPayMethod(String value) { payMethod = value; }
	public String getPayReference() { return payReference; }
	public void setPayReference(String value) { payReference = value; }
	public BigDecimal getInputTaxRate() { return inputTaxRate; }
	public void setInputTaxRate(BigDecimal value) { inputTaxRate = value; }
	public LocalDateTime getPaidAt() { return paidAt; }
	public void setPaidAt(LocalDateTime value) { paidAt = value; }
	public List<CashEntry> getHistory() { return history; }
	public Integer getVegetarianCount() { return vegetarianCount; }
	public void setVegetarianCount(Integer value) { vegetarianCount = value; }
}
