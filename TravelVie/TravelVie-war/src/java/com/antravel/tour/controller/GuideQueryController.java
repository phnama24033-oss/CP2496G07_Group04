package com.antravel.tour.controller;

import com.antravel.common.BaseController;
import com.antravel.common.IConstants;
import com.antravel.tour.service.GuideQueryService;
import com.antravel.tour.service.GuideQueryView;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.primefaces.PrimeFaces;

@Named
@ViewScoped
public class GuideQueryController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	@EJB
	private GuideQueryService guideQueryService;

	private static final DateTimeFormatter MONTH_FORMAT =
			DateTimeFormatter.ofPattern("MM/yyyy");
	private static final BigDecimal THOUSAND = new BigDecimal("1000");
	/** Trạng thái hoa hồng do GuideQueryService trả về và khóa chữ. */
	private static final Map<String, String> STATUS_KEYS = statusKeys();

	private String commissionMonth;
	private List<String> commissionMonths = new ArrayList<>();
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

	/**
	 * Tải hoa hồng, số tổng và biểu đồ. Số tổng và biểu đồ tính trên mọi
	 * chuyến, không theo bộ lọc của bảng.
	 */
	public void initializeCommission() {
		if (!isGuide()) {
			return;
		}
		runAction(() -> {
			Integer guideId = getCurrentUserId();
			commissions = guideQueryService.findMyCommissions(guideId,
					null, null);
			commissionMonths = commissions.stream()
					.filter(row -> row.getDeparture().getEndAt() != null)
					.map(row -> YearMonth.from(row.getDeparture()
							.getEndAt()).toString())
					.distinct().toList();
			commissionSummary = guideQueryService.getMyCommissionSummary(
					guideId, null, null);
			chart = guideQueryService.findMonthlyCommissionChart(guideId);
		}, null);
	}

	/**
	 * Lọc bảng hoa hồng theo tháng kết thúc chuyến và trạng thái.
	 */
	public void filterCommissions() {
		if (!isGuide()) {
			return;
		}
		runAction(() -> commissions = guideQueryService.findMyCommissions(
				getCurrentUserId(),
				commissionMonth == null || commissionMonth.isEmpty()
						? null : YearMonth.parse(commissionMonth).atDay(1),
				commissionStatus), null);
	}

	private boolean isGuide() {
		if (IConstants.ROLE_GUIDE.equals(getCurrentRole())) {
			return true;
		}
		addError("Bạn không có quyền xem dữ liệu này.");
		return false;
	}

	public void initializeHistory() {
		loadHistory();
	}

	public void loadHistory() {
		if (!isGuide()) {
			return;
		}
		runAction(() -> history = guideQueryService.findMyHistory(
				getCurrentUserId(), historyFrom, historyTo, historySearch),
				null);
	}

	/**
	 * Mở chi tiết một chuyến đã dẫn, chỉ hiện hộp thoại khi tìm thấy.
	 * @param departureId Mã chuyến
	 */
	public void openHistoryDetail(Integer departureId) {
		historyDetail = null;
		runAction(() -> historyDetail = guideQueryService.getHistoryDetail(
				getCurrentUserId(), departureId), null);
		PrimeFaces.current().ajax().addCallbackParam("found",
				historyDetail != null);
	}

	public void exportCommissions() {
		if (commissions.isEmpty()) {
			addError("Không có dữ liệu hoa hồng để xuất.");
			return;
	 }
	 // BOM để Excel đọc đúng tiếng Việt
	 StringBuilder csv = new StringBuilder(
			 "\uFEFFMã chuyến,Tên tour,Ngày kết thúc,Hoa hồng,Trạng thái,Ngày chi,Mã chứng từ\r\n");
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
			context.getExternalContext().setResponseContentType(
					"text/csv;charset=UTF-8");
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

	private static Map<String, String> statusKeys() {
		Map<String, String> keys = new LinkedHashMap<>();
		keys.put("Chưa tính", "guide.commission.status.none");
		keys.put("Đã tính", "guide.commission.status.calculated");
		keys.put("Chờ chi", "guide.commission.status.pending");
		keys.put("Đã chi", "guide.commission.status.paid");
		return keys;
	}

	public List<String> getCommissionStatuses() {
		return new ArrayList<>(STATUS_KEYS.keySet());
	}

	/**
	 * @param status Trạng thái hoa hồng
	 * @return Chữ theo ngôn ngữ đang chọn
	 */
	public String commissionStatusLabel(String status) {
		String key = STATUS_KEYS.get(status);
		return key == null ? status : TourText.get(key);
	}

	/**
	 * @param status Trạng thái hoa hồng
	 * @return Lớp màu của nhãn, dùng chung bảng màu trạng thái tour
	 */
	public String commissionTone(String status) {
		switch (status) {
			case "Đã chi":
				return "status-APPROVED";
			case "Chờ chi":
				return "status-PENDING";
			case "Đã tính":
				return "status-SCHEDULED";
			default:
				return "";
		}
	}

	/**
	 * @param rating Điểm trung bình, 0 nếu chưa ai chấm
	 * @return Điểm trên 5 hoặc chữ chưa có đánh giá
	 */
	public String ratingLabel(BigDecimal rating) {
		return rating == null || rating.signum() == 0
				? TourText.get("guide.rating.none")
				: rating.toPlainString() + "/5";
	}

	/**
	 * @param month Tháng dạng yyyy-MM
	 * @return Nhãn tháng dạng MM/yyyy
	 */
	public String monthLabel(String month) {
		return YearMonth.parse(month).format(MONTH_FORMAT);
	}

	/**
	 * @return Biểu đồ hoa hồng đã nhận 12 tháng gần nhất
	 */
	public TourChartJson getCommissionChart() {
		TourChartJson result = TourChartJson.columns(
				TourText.get("schedule.month"));
		List<BigDecimal> amounts = new ArrayList<>();
		for (GuideQueryView.MonthCommission month : chart) {
			result.label(month.getMonth(), month.getMonth());
			amounts.add(month.getAmount().divide(THOUSAND, 0,
					RoundingMode.HALF_UP));
		}
		return result.series(TourText.get("guide.commission.received"),
				amounts, TourChartJson.COLOR_MAIN)
				.measure(TourText.get("guide.commission.unit"));
	}

	/**
	 * @return Các tháng có chuyến đã dẫn, dạng yyyy-MM
	 */
	public List<String> getCommissionMonths() {
		return commissionMonths;
	}

	public String getCommissionMonth() { return commissionMonth; }
	public void setCommissionMonth(String value) { commissionMonth = value; }
	public String getCommissionStatus() { return commissionStatus; }
	public void setCommissionStatus(String value) { commissionStatus = value; }
	public List<GuideQueryView.CommissionRow> getCommissions() { return commissions; }
	public GuideQueryView.CommissionSummary getCommissionSummary() {
		return commissionSummary;
	}
	public LocalDate getHistoryFrom() { return historyFrom; }
	public void setHistoryFrom(LocalDate value) { historyFrom = value; }
	public LocalDate getHistoryTo() { return historyTo; }
	public void setHistoryTo(LocalDate value) { historyTo = value; }
	public String getHistorySearch() { return historySearch; }
	public void setHistorySearch(String value) { historySearch = value; }
	public List<GuideQueryView.HistoryRow> getHistory() { return history; }
	public GuideQueryView.HistoryDetail getHistoryDetail() { return historyDetail; }
}
