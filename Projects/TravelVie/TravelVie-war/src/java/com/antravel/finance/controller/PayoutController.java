//--------------------------- MAIN ---------------------------//
//  Filename	:	PayoutController.java
//  Purpose		:	Backing bean cua hoa hồng hướng dẫn viên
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
import com.antravel.entity.CashEntry;
import com.antravel.finance.service.PayoutService;
import com.antravel.finance.service.CommissionView;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Backing bean: Hoa hồng hướng dẫn viên.
 * @author Project Team
 */
@Named
@ViewScoped
public class PayoutController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private PayoutService payoutService;
	private List<CommissionView.DepartureCommissionRow> rows =
			new ArrayList<>();
	private Integer activeDepartureId;
	private BigDecimal suggestRate =
			BusinessRules.COMMISSION_RATE_PERCENT;
	private CommissionView.CommissionSuggestion suggestion;
	private Map<Integer, BigDecimal> guideAmounts =
			new LinkedHashMap<>();
	private Integer confirmGuideId;
	private String confirmationCode;

	public void loadCommissions() {
		try {
			rows = payoutService.findFinishedRows(getCurrentUserId());
	 } catch (BusinessException e) {
			rows = new ArrayList<>();
			addError(e.getMessage());
	 }
	}

	public void openCalculate(Integer departureId) {
		activeDepartureId = departureId;
		suggestRate = BusinessRules.COMMISSION_RATE_PERCENT;
		suggestion = null;
		guideAmounts = new LinkedHashMap<>();
		calculateSuggestion();
	}

	public void calculateSuggestion() {
		if (activeDepartureId == null) {
			return;
	 }
	 try {
			suggestion = payoutService.suggestCommission(
					getCurrentUserId(), activeDepartureId, suggestRate);
			guideAmounts.clear();
			for (CommissionView.GuideCommission guide
					: suggestion.getGuides()) {
				guideAmounts.put(guide.getGuideId(),
						guide.getSuggestedAmount());
		 }
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public void saveCommission() {
		try {
			List<CommissionView.GuideCommissionResult> saved =
					payoutService.saveCommissions(getCurrentUserId(),
							activeDepartureId, suggestRate, guideAmounts);
			addInfo("Đã lưu hoa hồng cho " + saved.size()
					+ " hướng dẫn viên.");
			loadCommissions();
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public void createPending(Integer departureId, Integer guideId) {
		try {
			CashEntry entry = payoutService.createCommissionPending(
					getCurrentUserId(), departureId, guideId);
			CommissionView.DepartureCommissionRow row = rows.stream()
					.filter(item -> departureId.equals(
							item.getDeparture().getDepartureId()))
					.findFirst().orElse(null);
			String name = row == null ? "#" + guideId
					: row.getGuides().stream()
							.filter(item -> guideId.equals(item.getGuideId()))
							.findFirst()
							.map(item -> item.getGuideName())
							.orElse("#" + guideId);
			addInfo("Đã tạo khoản chi hoa hồng "
					+ entry.getReferenceCode() + " cho " + name + ".");
			loadCommissions();
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public void openConfirmPaid(Integer departureId, Integer guideId) {
		activeDepartureId = departureId;
		confirmGuideId = guideId;
		confirmationCode = null;
	}

	public void confirmPaid() {
		try {
			payoutService.confirmCommissionPaid(getCurrentUserId(),
					activeDepartureId, confirmGuideId, confirmationCode);
			addInfo("Đã xác nhận chi hoa hồng.");
			loadCommissions();
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public void exportCommissions() {
		if (rows.isEmpty()) {
			addError("Không có dữ liệu để xuất.");
			return;
	 }
	 StringBuilder csv = new StringBuilder(
			 "Chuyến,Ngày,Doanh thu,Tên hướng dẫn viên,Hoa hồng,Trạng thái\r\n");
	 for (CommissionView.DepartureCommissionRow row : rows) {
			for (CommissionView.GuideCommissionResult guide
					: row.getGuides()) {
				csv.append(csvField(row.getTourName()))
						.append(',').append(row.getDeparture().getDepartureId())
						.append(',').append(formatDate(row.getDeparture().getEndAt()))
						.append(',').append(csvField(formatMoney(row.getRevenue())))
						.append(',').append(csvField(guide.getGuideName()))
						.append(',').append(csvField(formatMoney(guide.getAmount())))
						.append(',').append(csvField(row.getStatus()))
						.append("\r\n");
		 }
	 }
	 try {
			jakarta.faces.context.FacesContext context =
					jakarta.faces.context.FacesContext.getCurrentInstance();
			context.getExternalContext().responseReset();
			context.getExternalContext().setResponseContentType("text/csv");
			context.getExternalContext().setResponseHeader(
					"Content-Disposition",
					"attachment; filename=\"HoaHongHuongDanVien.csv\"");
			byte[] content = csv.toString().getBytes(
					java.nio.charset.StandardCharsets.UTF_8);
			context.getExternalContext().setResponseContentLength(content.length);
			context.getExternalContext().getResponseOutputStream().write(content);
			context.responseComplete();
	 } catch (java.io.IOException e) {
			addError("Không thể xuất bảng hoa hồng.");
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
	public String formatDate(LocalDateTime value) {
		return value == null ? "" : value.format(
				DateTimeFormatter.ofPattern("dd/MM/yyyy"));
	}
	public BigDecimal getTotalPending() {
		BigDecimal total = BigDecimal.ZERO;
		for (CommissionView.DepartureCommissionRow row : rows) {
			if ("Chờ chi".equals(row.getStatus())) {
				for (CommissionView.GuideCommissionResult guide
						: row.getGuides()) {
					total = total.add(guide.getAmount());
			 }
		 }
	 }
	 return total;
	}

	public BigDecimal getRowTotal(
			CommissionView.DepartureCommissionRow row) {
		BigDecimal total = BigDecimal.ZERO;
		if (row == null) return total;
		for (CommissionView.GuideCommissionResult guide
				: row.getGuides()) {
			if (guide.getAmount() != null) {
				total = total.add(guide.getAmount());
		 }
	 }
	 return total;
	}

	public List<CommissionView.DepartureCommissionRow> getRows() { return rows; }
	public CommissionView.CommissionSuggestion getSuggestion() { return suggestion; }
	public BigDecimal getSuggestRate() { return suggestRate; }
	public void setSuggestRate(BigDecimal value) { suggestRate = value; }
	public Map<Integer, BigDecimal> getGuideAmounts() { return guideAmounts; }
	public String getConfirmationCode() { return confirmationCode; }
	public void setConfirmationCode(String value) { confirmationCode = value; }
}
