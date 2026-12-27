package com.antravel.finance.controller;

import com.antravel.common.BaseController;
import com.antravel.common.IConstants;
import com.antravel.common.BusinessException;
import com.antravel.finance.service.FinanceQueryService;
import com.antravel.finance.service.FinancePaymentView;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.IOException;
import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import org.primefaces.model.FilterMeta;
import org.primefaces.model.LazyDataModel;
import org.primefaces.model.SortMeta;
import org.primefaces.model.SortOrder;

@Named
@ViewScoped
public class FinanceQueryController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final String SESSION_STATUS = "finance.booking.status";
	private static final String SESSION_PAYMENT = "finance.payment.status";
	private static final String SESSION_RECONCILED =
			"finance.reconciliation.status";
	private static final String SESSION_FROM = "finance.fromDate";
	private static final String SESSION_TO = "finance.toDate";
	private static final String SESSION_TOUR = "finance.tourId";
	private static final String SESSION_SEARCH = "finance.search";

	@EJB
	private FinanceQueryService financeQueryService;

	private String bookingStatus;
	private String paymentStatus;
	private String reconciliationStatus;
	private LocalDate fromDate;
	private LocalDate toDate;
	private Integer tourId;
	private String searchText;
	private LazyDataModel<FinancePaymentView.BookingPaymentRow> paymentModel;
	private FinancePaymentView.PaymentTotals totals =
			new FinancePaymentView.PaymentTotals(
					BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
	private FinancePaymentView.BookingPaymentDetail selectedDetail;
	private Map<String, Long> chips = new LinkedHashMap<>();
	private Map<Integer, String> tourOptions = new LinkedHashMap<>();
	private boolean initialized;

	public void initialize() {
		if (initialized) {
			return;
		}
		initialized = true;
		if (!IConstants.ROLE_ACCOUNTANT.equals(getCurrentRole())
				&& !IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
			addError(getCurrentUserId() == null
					? "Phiên làm việc đã hết hạn. Vui lòng đăng nhập lại."
					: "Bạn không có quyền thực hiện thao tác này.");
			return;
		}
		restoreFilters();
		paymentModel = createLazyModel();
		try {
			tourOptions = financeQueryService.findTourOptions(
					getCurrentUserId());
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
		refresh();
	}

	public void applyFilter() {
		try {
			if (fromDate != null && toDate != null
					&& fromDate.isAfter(toDate)) {
				addError("Khoảng ngày không hợp lệ: ngày bắt đầu phải trước ngày kết thúc.");
				return;
			}
			saveFilters();
			refresh();
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	public void quickUnreconciled() {
		reconciliationStatus = "Chưa đối chiếu";
		applyFilter();
	}

	public void quickPending() {
		paymentStatus = "Chờ xác nhận";
		applyFilter();
	}

	private void refresh() {
		try {
			totals = financeQueryService.findBookingPaymentTotals(
					getCurrentUserId(), bookingStatus, paymentStatus,
					reconciliationStatus, fromDate, toDate, tourId,
					searchText);
			chips = financeQueryService.countBookingPaymentChips(
					getCurrentUserId());
			long count = financeQueryService.countBookingPayments(
					getCurrentUserId(), bookingStatus, paymentStatus,
					reconciliationStatus, fromDate, toDate, tourId,
					searchText);
			if (paymentModel != null) {
				paymentModel.setRowCount((int) Math.min(
						Integer.MAX_VALUE, count));
			}
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	private LazyDataModel<FinancePaymentView.BookingPaymentRow>
			createLazyModel() {
		return new LazyDataModel<FinancePaymentView.BookingPaymentRow>() {
			private static final long serialVersionUID = 1L;

			@Override
			public int count(Map<String, FilterMeta> filterBy) {
				return (int) Math.min(Integer.MAX_VALUE,
						financeQueryService.countBookingPayments(
								getCurrentUserId(), bookingStatus,
								paymentStatus, reconciliationStatus,
								fromDate, toDate, tourId, searchText));
			}

			@Override
			public List<FinancePaymentView.BookingPaymentRow> load(
					int first, int pageSize,
					Map<String, SortMeta> sortBy,
					Map<String, FilterMeta> filterBy) {
				String sortField = "createdAt";
				boolean ascending = false;
				if (sortBy != null && !sortBy.isEmpty()) {
					SortMeta sortMeta = sortBy.values().iterator().next();
					sortField = sortMeta.getField();
					ascending = sortMeta.getOrder() == SortOrder.ASCENDING;
				}
				return financeQueryService.findBookingPayments(
						getCurrentUserId(), bookingStatus, paymentStatus,
						reconciliationStatus, fromDate, toDate, tourId,
						searchText, first, pageSize, sortField, ascending);
			}
		};
	}

	public void openDetail(Integer bookingId) {
		try {
			selectedDetail = financeQueryService.getBookingPaymentDetail(
					bookingId, getCurrentUserId());
		} catch (BusinessException e) {
			selectedDetail = null;
			addError(e.getMessage());
		}
	}

	public void exportExcel() {
		try {
			byte[] content = financeQueryService.exportBookingPayments(
					getCurrentUserId(), bookingStatus, paymentStatus,
					reconciliationStatus, fromDate, toDate, tourId,
					searchText);
			FacesContext context = FacesContext.getCurrentInstance();
			context.getExternalContext().responseReset();
			context.getExternalContext().setResponseContentType(
					"application/vnd.ms-excel");
			context.getExternalContext().setResponseHeader(
					"Content-Disposition",
					"attachment; filename=\"DonThanhToan.xls\"");
			context.getExternalContext().setResponseContentLength(
					content.length);
			context.getExternalContext().getResponseOutputStream()
					.write(content);
			context.responseComplete();
		} catch (BusinessException e) {
			addError(e.getMessage());
		} catch (IOException e) {
			addError("Không thể xuất danh sách.");
		}
	}

	private void saveFilters() {
		Map<String, Object> session = FacesContext.getCurrentInstance()
				.getExternalContext().getSessionMap();
		session.put(SESSION_STATUS, bookingStatus);
		session.put(SESSION_PAYMENT, paymentStatus);
		session.put(SESSION_RECONCILED, reconciliationStatus);
		session.put(SESSION_FROM, fromDate);
		session.put(SESSION_TO, toDate);
		session.put(SESSION_TOUR, tourId);
		session.put(SESSION_SEARCH, searchText);
	}

	private void restoreFilters() {
		Map<String, Object> session = FacesContext.getCurrentInstance()
				.getExternalContext().getSessionMap();
		bookingStatus = stringValue(session.get(SESSION_STATUS));
		paymentStatus = stringValue(session.get(SESSION_PAYMENT));
		reconciliationStatus = stringValue(
				session.get(SESSION_RECONCILED));
		Object from = session.get(SESSION_FROM);
		Object to = session.get(SESSION_TO);
		if (from instanceof LocalDate) fromDate = (LocalDate) from;
		if (to instanceof LocalDate) toDate = (LocalDate) to;
		tourId = integerValue(session.get(SESSION_TOUR));
		searchText = stringValue(session.get(SESSION_SEARCH));
	}

	private String stringValue(Object value) {
		return value instanceof String ? (String) value : null;
	}

	private Integer integerValue(Object value) {
		if (value instanceof Number) {
			return ((Number) value).intValue();
		}
		return null;
	}

	public String paymentStatusLabel(
			FinancePaymentView.BookingPaymentRow row) {
		return row.getPaymentStatus();
	}

	public String paymentStatusStyle(String status) {
		if ("Đã thanh toán đủ".equals(status)) return "badge-success";
		if ("Chờ xác nhận".equals(status)) return "badge-processing";
		if ("Chưa thanh toán".equals(status)) return "badge-muted";
		if ("Đã hoàn".equals(status) || "Hoàn một phần".equals(status)) {
			return "badge-warning";
		}
		return "badge-muted";
	}

	public String bookingStatusLabel(String status) {
		if (IConstants.BOOKING_CONFIRMED.equals(status)) {
			return "Đã xác nhận";
		}
		if (IConstants.BOOKING_PENDING.equals(status)) {
			return "Chờ xác nhận";
		}
		if (IConstants.BOOKING_HOLDING.equals(status)) {
			return "Giữ chỗ";
		}
		if (IConstants.BOOKING_CANCELLED.equals(status)) {
			return "Đã hủy";
		}
		if (IConstants.BOOKING_EXPIRED.equals(status)) {
			return "Hết hạn";
		}
		if (IConstants.BOOKING_REJECTED.equals(status)) {
			return "Từ chối";
		}
		return status;
	}

	public String formatMoney(BigDecimal amount) {
		BigDecimal value = amount == null ? BigDecimal.ZERO
				: amount.setScale(0, RoundingMode.HALF_UP);
		String digits = value.abs().toBigInteger().toString();
		StringBuilder result = new StringBuilder();
		for (int i = 0; i < digits.length(); i++) {
			if (i > 0 && (digits.length() - i) % 3 == 0) {
				result.append('.');
			}
			result.append(digits.charAt(i));
		}
		return (value.signum() < 0 ? "-" : "") + result + " ₫";
	}

	public String formatDate(java.time.LocalDateTime value) {
		return value == null ? ""
				: value.format(DateTimeFormatter.ofPattern(
						"dd/MM/yyyy"));
	}

	public LazyDataModel<FinancePaymentView.BookingPaymentRow>
			getPaymentModel() { return paymentModel; }
	public FinancePaymentView.PaymentTotals getTotals() { return totals; }
	public FinancePaymentView.BookingPaymentDetail getSelectedDetail() {
		return selectedDetail;
	}
	public Map<String, Long> getChips() { return chips; }
	public Map<Integer, String> getTourOptions() { return tourOptions; }
	public String getBookingStatus() { return bookingStatus; }
	public void setBookingStatus(String value) { bookingStatus = value; }
	public String getPaymentStatus() { return paymentStatus; }
	public void setPaymentStatus(String value) { paymentStatus = value; }
	public String getReconciliationStatus() {
		return reconciliationStatus;
	}
	public void setReconciliationStatus(String value) {
		reconciliationStatus = value;
	}
	public LocalDate getFromDate() { return fromDate; }
	public void setFromDate(LocalDate value) { fromDate = value; }
	public LocalDate getToDate() { return toDate; }
	public void setToDate(LocalDate value) { toDate = value; }
	public Integer getTourId() { return tourId; }
	public void setTourId(Integer value) { tourId = value; }
	public String getSearchText() { return searchText; }
	public void setSearchText(String value) { searchText = value; }
}
