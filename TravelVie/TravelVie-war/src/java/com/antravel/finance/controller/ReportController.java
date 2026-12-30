//--------------------------- MAIN ---------------------------//
//  Filename	:	ReportController.java
//  Purpose		:	Backing bean cua báo cáo tài chính và đặt tour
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
import com.antravel.common.LookupService;
import com.antravel.entity.DmCategory;
import com.antravel.entity.Tour;
import com.antravel.finance.service.ReportService;
import com.antravel.finance.service.ReportView;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Backing bean: Báo cáo tài chính và đặt tour.
 * @author Project Team
 */
@Named
@ViewScoped
public class ReportController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private ReportService reportService;
	@EJB
	private LookupService lookupService;
	private LocalDate fromDate;
	private LocalDate toDate;
	private Integer tourId;
	private Integer categoryId;
	private String groupBy = "MONTH";
	private ReportView.FinanceReport financeReport;
	private ReportView.RevenueReport revenueReport;
	private ReportView.AdminDashboard adminDashboard;
	private java.util.List<ReportView.PendingAdminRow> pendingRows =
			new java.util.ArrayList<>();
	private String detailStatus;
	private BigDecimal minAmount;
	private BigDecimal maxAmount;
	private String detailSearch;
	private org.primefaces.model.LazyDataModel<
			ReportView.BookingDetailRow> detailModel;
	private boolean autoRefresh = true;
	private java.util.List<ReportView.TourReportRow> tourRows =
			new java.util.ArrayList<>();
	private java.util.List<ReportView.GuideReportRow> guideRows =
			new java.util.ArrayList<>();
	private java.util.List<ReportView.CategoryReportRow> categoryRows =
			new java.util.ArrayList<>();
	private java.util.List<ReportView.DelayReportRow> delayRows =
			new java.util.ArrayList<>();
	private ReportView.CreatorRevenueReport creatorRevenueReport;
	private Integer creatorTourId;

	public void initializeFinance() {
		restoreFilter();
		loadFinance();
	}
	public void initializeRevenue() {
		restoreFilter();
		loadRevenue();
	}

	public void initializeDashboard() {
		restoreFilter();
		loadDashboard();
	}

	public void loadDashboard() {
		if (!canView()) {
			addError("Bạn không có quyền xem báo cáo này.");
			return;
	 }
	 if (!validateFilter()) return;
	 try {
			saveFilter();
			adminDashboard = reportService.loadAdminDashboard(
					getCurrentUserId(), fromDate, toDate);
			pendingRows = reportService.findPendingAdmin(
					getCurrentUserId());
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public void initializeDetails() {
		restoreFilter();
		detailModel = createDetailModel();
		loadDetails();
	}

	public void loadDetails() {
		if (!canView()) {
			addError("Bạn không có quyền xem báo cáo này.");
			return;
	 }
	 if (!validateFilter()) return;
	 if (minAmount != null && maxAmount != null
				&& minAmount.compareTo(maxAmount) > 0) {
			addError("Khoảng tiền không hợp lệ: giá trị nhỏ nhất "
					+ "phải không lớn hơn giá trị lớn nhất.");
			return;
	 }
	 if (detailModel == null) {
			detailModel = createDetailModel();
	 }
	 saveFilter();
	 detailModel.setRowCount((int) reportService.countBookingDetails(
				getCurrentUserId(), fromDate, toDate,
				detailStatus, tourId, categoryId,
				minAmount, maxAmount, detailSearch));
	}

	private org.primefaces.model.LazyDataModel<
			ReportView.BookingDetailRow> createDetailModel() {
		return new org.primefaces.model.LazyDataModel<
				ReportView.BookingDetailRow>() {
			private static final long serialVersionUID = 1L;
			@Override
			public List<ReportView.BookingDetailRow> load(
					int first, int pageSize,
					java.util.Map<String,
							org.primefaces.model.SortMeta> sortBy,
					java.util.Map<String,
							org.primefaces.model.FilterMeta> filterBy) {
				String sortField = "createdAt";
				boolean ascending = false;
				if (sortBy != null && !sortBy.isEmpty()) {
					org.primefaces.model.SortMeta sortMeta =
							sortBy.values().iterator().next();
					sortField = sortMeta.getField();
					ascending = sortMeta.getOrder()
							== org.primefaces.model.SortOrder.ASCENDING;
			 }
			 try {
					return reportService.findBookingDetails(
							getCurrentUserId(), fromDate, toDate,
							detailStatus, tourId, categoryId,
							minAmount, maxAmount, detailSearch,
							first, pageSize, sortField, ascending)
							.getRows();
			 } catch (BusinessException e) {
					addError(e.getMessage());
					return java.util.List.of();
			 }
			}
			@Override
			public int count(
					java.util.Map<String, org.primefaces.model.FilterMeta>
							filterBy) {
				return (int) java.lang.Math.min(
						Integer.MAX_VALUE,
						reportService.countBookingDetails(
								getCurrentUserId(), fromDate, toDate,
								detailStatus, tourId, categoryId,
								minAmount, maxAmount, detailSearch));
			}
		};
	}

	public void initializePending() {
		if (!canView()) {
			addError("Bạn không có quyền xem báo cáo này.");
			return;
	 }
	 try {
			pendingRows = reportService.findPendingAdmin(
					getCurrentUserId());
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public void initializeTourReport() {
		restoreFilter();
		loadTourReport();
	}
	public void loadTourReport() {
		if (!validateFilter()) return;
		try {
			saveFilter();
			tourRows = reportService.findTourReport(
					getCurrentUserId(), fromDate, toDate);
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}
	public void initializeGuideReport() {
		restoreFilter();
		loadGuideReport();
	}
	public void loadGuideReport() {
		if (!validateFilter()) return;
		try {
			saveFilter();
			guideRows = reportService.findGuideReport(
					getCurrentUserId(), fromDate, toDate);
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}
	public void initializeCategoryReport() {
		restoreFilter();
		loadCategoryReport();
	}
	public void loadCategoryReport() {
		if (!validateFilter()) return;
		try {
			saveFilter();
			categoryRows = reportService.findCategoryReport(
					getCurrentUserId(), fromDate, toDate);
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}
	public void initializeDelayReport() {
		restoreFilter();
		loadDelayReport();
	}
	public void loadDelayReport() {
		if (!validateFilter()) return;
		try {
			saveFilter();
			delayRows = reportService.findDelayReport(
					getCurrentUserId(), fromDate, toDate);
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}

	public void initializeCreatorRevenue() {
	 restoreFilter();
	 loadCreatorRevenue();
	}

	public void loadCreatorRevenue() {
	 if (!IConstants.ROLE_OPERATOR.equals(getCurrentRole())) {
		addError("Bạn không có quyền xem báo cáo này.");		return;	 }
	 if (!validateFilter()) return;
	 try {
		saveFilter();		creatorRevenueReport =				reportService.revenueByCreator(						getCurrentUserId(), fromDate, toDate,						creatorTourId);	 } catch (BusinessException e) {
		addError(e.getMessage());	 }
	}

	public List<Tour> getMyTourOptions() {
	 if (!IConstants.ROLE_OPERATOR.equals(getCurrentRole())) {
		return java.util.List.of();	 }
	 return lookupService.findToursByCreator(getCurrentUserId());	}

	public void loadFinance() {
		if (!canView()) {
			addError("Bạn không có quyền xem báo cáo này.");
			return;
	 }
	 if (!validateFilter()) return;
	 try {
			saveFilter();
			financeReport = reportService.loadFinanceReport(
					getCurrentUserId(), fromDate, toDate,
					tourId, categoryId, groupBy);
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}
	public void loadRevenue() {
		if (!canView()) {
			addError("Bạn không có quyền xem báo cáo này.");
			return;
	 }
	 if (!validateFilter()) return;
	 try {
			saveFilter();
			revenueReport = reportService.loadRevenueReport(
					getCurrentUserId(), fromDate, toDate,
					tourId, categoryId, groupBy);
	 } catch (BusinessException e) {
			addError(e.getMessage());
	 }
	}
	private boolean canView() {
		String role = getCurrentRole();
		return IConstants.ROLE_ACCOUNTANT.equals(role)
				|| IConstants.ROLE_ADMIN.equals(role);
	}
	private boolean validateFilter() {
		if (fromDate == null || toDate == null
				|| fromDate.isAfter(toDate)) {
			addError("Khoảng ngày không hợp lệ: ngày bắt đầu phải trước ngày kết thúc.");
			return false;
	 }
	 long days = java.time.temporal.ChronoUnit.DAYS.between(
				fromDate, toDate);
	 if (days > 365) {
			addError("Khoảng thời gian tối đa là 366 ngày.");
			return false;
	 }
	 return true;
	}
	private void saveFilter() {
		Map<String,Object> session = FacesContext.getCurrentInstance()
				.getExternalContext().getSessionMap();
		session.put("reportFromDate", fromDate);
		session.put("reportToDate", toDate);
		session.put("reportTourId", tourId);
		session.put("reportCategoryId", categoryId);
		session.put("reportGroupBy", groupBy);
	}
	private void restoreFilter() {
		Map<String,Object> session = FacesContext.getCurrentInstance()
				.getExternalContext().getSessionMap();
		if (fromDate == null) {
			Object savedFrom = session.get("reportFromDate");
			Object savedTo = session.get("reportToDate");
			fromDate = savedFrom == null ? null : (LocalDate) savedFrom;
			toDate = savedTo == null ? null : (LocalDate) savedTo;
			tourId = (Integer) session.get("reportTourId");
			categoryId = (Integer) session.get("reportCategoryId");
			Object savedGroup = session.get("reportGroupBy");
			if (savedGroup != null) groupBy = String.valueOf(savedGroup);
	 }
	 if (fromDate == null) {
			toDate = LocalDate.now(
					ZoneId.of("Asia/Ho_Chi_Minh"));
			fromDate = toDate.withDayOfMonth(1);
	 }
	}
	public List<Tour> getTourOptions() {
		return lookupService.findAllTours();
	}
	public List<DmCategory> getCategoryOptions() {
		return lookupService.findVisibleCategories();
	}
	public List<ReportExportRow> getFinanceExportRows() {
		List<ReportExportRow> rows = new java.util.ArrayList<>();
		if (financeReport == null) {
			return rows;
		}
		rows.add(new ReportExportRow("Bộ lọc", "Thời gian",
				"Từ ngày", fromDate, "Đến ngày", toDate,
				"Nhóm theo", groupBy));
		rows.add(new ReportExportRow("Bộ lọc", "Tour / danh mục",
				"Tour ID", tourId, "Danh mục ID", categoryId,
				null, null));
		addMetric(rows, "Tổng quan", "Tổng thu",
				financeReport.getTotalIn());
		addMetric(rows, "Tổng quan", "Tổng chi",
				financeReport.getTotalOut());
		addMetric(rows, "Tổng quan", "Chênh lệch",
				financeReport.getDifference());
		addMetric(rows, "Tổng quan", "Thuế đầu ra",
				financeReport.getOutputTax());
		addMetric(rows, "Tổng quan", "Thuế đầu vào",
				financeReport.getInputTax());
		addMetric(rows, "Tổng quan",
				"Chênh lệch thuế (dương: tạm phải nộp)",
				financeReport.getPayableTax());
		addMetric(rows, "Tổng quan", "Công nợ còn lại",
				financeReport.getDebtRemaining());
		addMetric(rows, "Tổng quan", "Hoàn tiền chờ xử lý",
				financeReport.getPendingRefund());
		addMetric(rows, "Tổng quan", "Chênh lệch kỳ trước",
				financeReport.getPreviousDifference());
		addMetric(rows, "Tổng quan", "Tỷ lệ thay đổi (%)",
				financeReport.getDifferencePercent());
		for (ReportView.AmountRow row : financeReport.getPeriodRows()) {
			rows.add(new ReportExportRow("Theo kỳ", row.getLabel(),
					"Thu", row.getInAmount(), "Chi", row.getOutAmount(),
					"Chênh lệch", row.getAmount()));
		}
		for (ReportView.AmountRow row : financeReport.getTypeRows()) {
			rows.add(new ReportExportRow("Theo loại", row.getLabel(),
					"Thu", row.getInAmount(), "Chi", row.getOutAmount(),
					"Chênh lệch", row.getAmount()));
		}
		for (ReportView.DebtRow row : financeReport.getDebtRows()) {
			rows.add(new ReportExportRow("Công nợ đối tác",
					row.getPartnerName() + " (" + row.getPartnerType() + ")",
					"Công nợ", row.getDebtAmount(),
					"Đã trả", row.getPaidAmount(),
					"Còn lại", row.getRemainingAmount()));
		}
		return rows;
	}

	public List<ReportExportRow> getRevenueExportRows() {
		List<ReportExportRow> rows = new java.util.ArrayList<>();
		if (revenueReport == null) {
			return rows;
		}
		rows.add(new ReportExportRow("Bộ lọc", "Thời gian",
				"Từ ngày", fromDate, "Đến ngày", toDate,
				"Nhóm theo", groupBy));
		rows.add(new ReportExportRow("Bộ lọc", "Tour / danh mục",
				"Tour ID", tourId, "Danh mục ID", categoryId,
				null, null));
		addMetric(rows, "Tổng quan", "Tổng doanh thu",
				revenueReport.getTotalRevenue());
		addMetric(rows, "Tổng quan", "Doanh thu bảo hiểm",
				revenueReport.getInsuranceRevenue());
		addMetric(rows, "Tổng quan", "Doanh thu kỳ trước",
				revenueReport.getPreviousRevenue());
		addMetric(rows, "Tổng quan", "Tỷ lệ thay đổi (%)",
				revenueReport.getDifferencePercent());
		for (ReportView.AmountRow row : revenueReport.getPeriodRows()) {
			addMetric(rows, "Theo kỳ", row.getLabel(), row.getAmount());
		}
		for (ReportView.AmountRow row : revenueReport.getTourRows()) {
			addMetric(rows, "Theo tour", row.getLabel(), row.getAmount());
		}
		for (ReportView.AmountRow row : revenueReport.getCategoryRows()) {
			addMetric(rows, "Theo danh mục", row.getLabel(),
					row.getAmount());
		}
		return rows;
	}

	private void addMetric(List<ReportExportRow> rows, String section,
			String label, Object value) {
		rows.add(new ReportExportRow(section, label,
				"Giá trị", value, null, null, null, null));
	}

	public void exportCsv(String reportType) {
		try {
			StringBuilder csv = new StringBuilder("\uFEFF");
			if ("FINANCE".equals(reportType) && financeReport != null) {
				appendReportRows(csv, getFinanceExportRows());
			} else if ("REVENUE".equals(reportType)
					&& revenueReport != null) {
				appendReportRows(csv, getRevenueExportRows());
			} else if ("BOOKINGS".equals(reportType)) {
				csv.append("Ma don,Khach,Tour,Chuyen,Trang thai,Tong tien,Thuc thu,Ngay dat\r\n");
				ReportView.BookingDetailPage page =
						reportService.findBookingDetails(
								getCurrentUserId(), fromDate, toDate,
								detailStatus, tourId, categoryId,
								minAmount, maxAmount, detailSearch,
								0, 100000, "createdAt", false);
				for (ReportView.BookingDetailRow row : page.getRows()) {
					csv.append(row.getBookingId()).append(',')
							.append(csvField(row.getCustomerName())).append(',')
							.append(csvField(row.getTourName())).append(',')
							.append(csvField(row.getDepartureName())).append(',')
							.append(csvField(row.getStatus())).append(',')
							.append(csvField(row.getTotalAmount())).append(',')
							.append(csvField(row.getPaidAmount())).append(',')
							.append(csvField(formatDate(row.getCreatedAt())))
							.append("\r\n");
			 }
			} else if ("PENDING".equals(reportType)) {
				if (pendingRows.isEmpty()) {
					addError("Không có dữ liệu để xuất.");
					return;
			 }
				csv.append("Ma don,Khach,Tour,Thoi gian cho,Uu tien,Gui lai\r\n");
				for (ReportView.PendingAdminRow row : pendingRows) {
					csv.append(row.getBooking().getBookingId()).append(',')
							.append(csvField(row.getBooking().getContactName())).append(',')
							.append(csvField(row.getTourName())).append(',')
							.append(csvField(waitingLabel(row))).append(',')
							.append(row.getBooking().getPriority()).append(',')
							.append(row.isResent() ? "Co" : "Khong")
							.append("\r\n");
			 }
			} else if ("TOUR".equals(reportType)) {
				csv.append("Tour,Loai,So chuyen,So don,So khach,Doanh thu,Ty le huy,Danh gia\r\n");
				for (ReportView.TourReportRow row : tourRows) {
					csv.append(csvField(row.getTourName())).append(',')
							.append(csvField(row.getTourType())).append(',')
							.append(row.getDepartureCount()).append(',')
							.append(row.getBookingCount()).append(',')
							.append(row.getPassengerCount()).append(',')
							.append(csvField(row.getRevenue())).append(',')
							.append(csvField(row.getCancellationRate())).append(',')
							.append(csvField(row.getAverageRating()))
							.append("\r\n");
			 }
			} else if ("GUIDE".equals(reportType)) {
				csv.append("Huong dan vien,So chuyen,So khach,Doanh thu,Hoa hong da chi,Danh gia,So lan tre\r\n");
				for (ReportView.GuideReportRow row : guideRows) {
					csv.append(csvField(row.getGuideName())).append(',')
							.append(row.getDepartureCount()).append(',')
							.append(row.getPassengerCount()).append(',')
							.append(csvField(row.getRevenue())).append(',')
							.append(csvField(row.getCommissionPaid())).append(',')
							.append(csvField(row.getAverageRating())).append(',')
							.append(row.getDelayCount()).append("\r\n");
			 }
			} else if ("CATEGORY".equals(reportType)) {
				csv.append("Danh muc,So don,Doanh thu,Ty trong\r\n");
				for (ReportView.CategoryReportRow row : categoryRows) {
					csv.append(csvField(row.getCategoryName())).append(',')
							.append(row.getBookingCount()).append(',')
							.append(csvField(row.getRevenue())).append(',')
							.append(csvField(row.getSharePercent()))
							.append("\r\n");
			 }
			} else if ("DELAY".equals(reportType)) {
				csv.append("Chuyen,Tour,So check-in,So lan tre,Do tre lon nhat,Ty le tre\r\n");
				for (ReportView.DelayReportRow row : delayRows) {
					csv.append(row.getDepartureId()).append(',')
							.append(csvField(row.getTourName())).append(',')
							.append(row.getCheckinCount()).append(',')
							.append(row.getDelayCount()).append(',')
							.append(csvField(row.getMaxDelayMinutes())).append(',')
							.append(csvField(row.getDelayRate()))
							.append("\r\n");
			 }
			} else if ("CREATOR".equals(reportType)) {
				if (creatorRevenueReport == null
						|| creatorRevenueReport.getTourRows().isEmpty()) {
					addError("Không có dữ liệu để xuất.");
					return;
			 }
				csv.append("Tour,So chuyen,So don,So khach,Doanh thu,Danh gia\r\n");
				for (ReportView.CreatorTourRow row
						: creatorRevenueReport.getTourRows()) {
					csv.append(csvField(row.getTourName())).append(',')
							.append(row.getDepartureCount()).append(',')
							.append(row.getBookingCount()).append(',')
							.append(row.getPassengerCount()).append(',')
							.append(csvField(row.getRevenue())).append(',')
							.append(csvField(row.getAverageRating()))
							.append("\r\n");
			 }
			} else {
				addError("Không có dữ liệu để xuất.");
				return;
		 }
			FacesContext context = FacesContext.getCurrentInstance();
			context.getExternalContext().responseReset();
			context.getExternalContext().setResponseContentType("text/csv");
			String title = "BaoCao_" + reportType + "_"
					+ formatDateFile(fromDate) + "_"
					+ formatDateFile(toDate) + ".csv";
			context.getExternalContext().setResponseHeader(
					"Content-Disposition",
					"attachment; filename=\"" + title + "\"");
			byte[] content = csv.toString().getBytes(StandardCharsets.UTF_8);
			context.getExternalContext().setResponseContentLength(content.length);
			context.getExternalContext().getResponseOutputStream().write(content);
			context.responseComplete();
	 } catch (java.io.IOException e) {
			addError("Không thể xuất báo cáo.");
	 }
	}
	private void appendReportRows(StringBuilder csv,
			List<ReportExportRow> rows) {
		csv.append("Phần,Chỉ tiêu,Chỉ số 1,Giá trị 1,")
				.append("Chỉ số 2,Giá trị 2,Chỉ số 3,Giá trị 3\r\n");
		for (ReportExportRow row : rows) {
			csv.append(csvField(row.getSection())).append(',')
					.append(csvField(row.getLabel())).append(',')
					.append(csvField(row.getMetric1())).append(',')
					.append(csvField(row.getValue1())).append(',')
					.append(csvField(row.getMetric2())).append(',')
					.append(csvField(row.getValue2())).append(',')
					.append(csvField(row.getMetric3())).append(',')
					.append(csvField(row.getValue3())).append("\r\n");
		}
	}

	public static final class ReportExportRow
			implements Serializable {
		private static final long serialVersionUID = 1L;
		private final String section;
		private final String label;
		private final String metric1;
		private final Object value1;
		private final String metric2;
		private final Object value2;
		private final String metric3;
		private final Object value3;

		private ReportExportRow(String section, String label,
				String metric1, Object value1,
				String metric2, Object value2,
				String metric3, Object value3) {
			this.section = section;
			this.label = label;
			this.metric1 = metric1;
			this.value1 = value1;
			this.metric2 = metric2;
			this.value2 = value2;
			this.metric3 = metric3;
			this.value3 = value3;
		}

		public String getSection() { return section; }
		public String getLabel() { return label; }
		public String getMetric1() { return metric1; }
		public Object getValue1() { return value1; }
		public String getMetric2() { return metric2; }
		public Object getValue2() { return value2; }
		public String getMetric3() { return metric3; }
		public Object getValue3() { return value3; }
	}
	private String csvField(Object value) {
		String text = value == null ? "" : String.valueOf(value);
		return "\"" + text.replace("\"", "\"\"") + "\"";
	}
	public String formatDateFile(LocalDate date) {
		return date == null ? "" : date.format(
				DateTimeFormatter.ofPattern("yyyyMMdd"));
	}
	public String formatMoney(BigDecimal amount) {
		NumberFormat formatter =
				NumberFormat.getInstance(new Locale("vi", "VN"));
		formatter.setMaximumFractionDigits(0);
		formatter.setMinimumFractionDigits(0);
		return formatter.format(amount == null ? BigDecimal.ZERO : amount)
				+ " ₫";
	}
	public ReportView.FinanceReport getFinanceReport() { return financeReport; }
	public ReportView.RevenueReport getRevenueReport() { return revenueReport; }
	public ReportView.AdminDashboard getAdminDashboard() { return adminDashboard; }
	public java.util.List<ReportView.PendingAdminRow> getPendingRows() {
		return pendingRows;
	}
	public org.primefaces.model.LazyDataModel<
			ReportView.BookingDetailRow> getDetailModel() { return detailModel; }
	public String getDetailStatus() { return detailStatus; }
	public void setDetailStatus(String value) { detailStatus = value; }
	public BigDecimal getMinAmount() { return minAmount; }
	public void setMinAmount(BigDecimal value) { minAmount = value; }
	public BigDecimal getMaxAmount() { return maxAmount; }
	public void setMaxAmount(BigDecimal value) { maxAmount = value; }
	public String getDetailSearch() { return detailSearch; }
	public void setDetailSearch(String value) { detailSearch = value; }
	public boolean isAutoRefresh() { return autoRefresh; }
	public void setAutoRefresh(boolean value) { autoRefresh = value; }
	public java.util.List<ReportView.TourReportRow> getTourRows() {
		return tourRows;
	}
	public java.util.List<ReportView.GuideReportRow> getGuideRows() {
		return guideRows;
	}
	public java.util.List<ReportView.CategoryReportRow> getCategoryRows() {
		return categoryRows;
	}
	public java.util.List<ReportView.DelayReportRow> getDelayRows() {
		return delayRows;
	}
	public ReportView.CreatorRevenueReport getCreatorRevenueReport() {
		return creatorRevenueReport;
	}
	public Integer getCreatorTourId() { return creatorTourId; }
	public void setCreatorTourId(Integer value) { creatorTourId = value; }
	public String formatDate(java.time.LocalDateTime value) {
		return value == null ? "" : value.format(
				DateTimeFormatter.ofPattern("dd/MM/yyyy"));
	}
	public String waitingLabel(
			ReportView.PendingAdminRow row) {
		long minutes = row.getWaitingMinutes();
		if (minutes < 60) return minutes + " phút";
		if (minutes < 24 * 60) return (minutes / 60) + " giờ";
		return (minutes / (24 * 60)) + " ngày";
	}
	public boolean isPendingOverdue(
			ReportView.PendingAdminRow row) {
		return row.getWaitingMinutes() > 2 * 24 * 60;
	}
	public LocalDate getFromDate() { return fromDate; }
	public void setFromDate(LocalDate value) { fromDate = value; }
	public LocalDate getToDate() { return toDate; }
	public void setToDate(LocalDate value) { toDate = value; }
	public Integer getTourId() { return tourId; }
	public void setTourId(Integer value) { tourId = value; }
	public Integer getCategoryId() { return categoryId; }
	public void setCategoryId(Integer value) { categoryId = value; }
	public String getGroupBy() { return groupBy; }
	public void setGroupBy(String value) { groupBy = value; }
}
