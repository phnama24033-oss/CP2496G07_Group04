package com.antravel.tour.controller;

import com.antravel.common.BaseController;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.tour.service.GuideQueryService;
import com.antravel.tour.service.GuideQueryView;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Named
@ViewScoped
public class GuideQueryController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	@EJB
	private GuideQueryService guideQueryService;

	private LocalDate commissionMonth;
	private String commissionStatus;
	private List<GuideQueryView.CommissionRow> commissions =
			new ArrayList<>();
	private GuideQueryView.CommissionSummary commissionSummary =
			new GuideQueryView.CommissionSummary(
					BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
	private List<GuideQueryView.MonthCommission> chart =
			new ArrayList<>();

	private LocalDate historyFrom;
	private LocalDate historyTo;
	private String historySearch;
	private List<GuideQueryView.HistoryRow> history =
			new ArrayList<>();
	private GuideQueryView.HistoryDetail historyDetail;

	public void initializeCommission() {
		loadCommissions();
	}

	public void loadCommissions() {
		if (!IConstants.ROLE_GUIDE.equals(getCurrentRole())) {
			addError("Bạn không có quyền xem dữ liệu này.");
			return;
	 }
	 try {
			commissions = guideQueryService.findMyCommissions(
					getCurrentUserId(), commissionMonth,
					commissionStatus);
			commissionSummary =
					guideQueryService.getMyCommissionSummary(
							getCurrentUserId(), commissionMonth,
							commissionStatus);
			chart = guideQueryService.findMonthlyCommissionChart(
					getCurrentUserId());
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public void initializeHistory() {
		loadHistory();
	}

	public void loadHistory() {
		if (!IConstants.ROLE_GUIDE.equals(getCurrentRole())) {
			addError("Bạn không có quyền xem dữ liệu này.");
			return;
	 }
	 try {
			history = guideQueryService.findMyHistory(
					getCurrentUserId(), historyFrom, historyTo,
					historySearch);
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public void openHistoryDetail(Integer departureId) {
		try {
			historyDetail = guideQueryService.getHistoryDetail(
					getCurrentUserId(), departureId);
	 } catch (BusinessException e) {
			historyDetail = null;
			addError(e.getMessage());
	 }
	}

	public void exportCommissions() {
		if (commissions.isEmpty()) {
			addError("Không có dữ liệu hoa hồng để xuất.");
			return;
	 }
	 StringBuilder csv = new StringBuilder(
			 "Chuyến,Tên tour,Ngày,Doanh thu hoa hồng,Trạng thái,Ngày chi,Mã chứng từ\r\n");
	 for (GuideQueryView.CommissionRow row : commissions) {
			csv.append(row.getDeparture().getDepartureId())
					.append(',').append(csvField(row.getTourName()))
					.append(',').append(csvField(formatDate(
							row.getDeparture().getEndAt())))
					.append(',').append(csvField(formatMoney(row.getCommission())))
					.append(',').append(csvField(row.getStatus()))
					.append(',').append(csvField(formatDateTime(row.getPaidAt())))
					.append(',').append(csvField(row.getReferenceCode()))
					.append("\r\n");
	 }
	 try {
			FacesContext context = FacesContext.getCurrentInstance();
			context.getExternalContext().responseReset();
			context.getExternalContext().setResponseContentType("text/csv");
			context.getExternalContext().setResponseHeader(
					"Content-Disposition",
					"attachment; filename=\"HoaHongCuaToi.csv\"");
			byte[] content = csv.toString().getBytes(StandardCharsets.UTF_8);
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
	public String formatDate(java.time.LocalDateTime value) {
		return value == null ? "" : value.format(
				DateTimeFormatter.ofPattern("dd/MM/yyyy"));
	}
	public String formatDateTime(java.time.LocalDateTime value) {
		return value == null ? "" : value.format(
				DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
	}

	public LocalDate getCommissionMonth() { return commissionMonth; }
	public void setCommissionMonth(LocalDate value) { commissionMonth = value; }
	public String getCommissionStatus() { return commissionStatus; }
	public void setCommissionStatus(String value) { commissionStatus = value; }
	public List<GuideQueryView.CommissionRow> getCommissions() { return commissions; }
	public GuideQueryView.CommissionSummary getCommissionSummary() {
		return commissionSummary;
	}
	public List<GuideQueryView.MonthCommission> getChart() { return chart; }
	public LocalDate getHistoryFrom() { return historyFrom; }
	public void setHistoryFrom(LocalDate value) { historyFrom = value; }
	public LocalDate getHistoryTo() { return historyTo; }
	public void setHistoryTo(LocalDate value) { historyTo = value; }
	public String getHistorySearch() { return historySearch; }
	public void setHistorySearch(String value) { historySearch = value; }
	public List<GuideQueryView.HistoryRow> getHistory() { return history; }
	public GuideQueryView.HistoryDetail getHistoryDetail() { return historyDetail; }
}
