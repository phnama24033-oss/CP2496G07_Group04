package com.antravel.booking.controller;

import com.antravel.booking.service.BookingService;
import com.antravel.booking.service.BookingView;
import com.antravel.common.BaseController;
import com.antravel.i18n.UiMessageLocalizer;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.booking.util.DeparturePassengerExportWriter;
import jakarta.ejb.EJB;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.model.SelectItem;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.IOException;
import java.io.Serializable;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.primefaces.event.SelectEvent;
import org.primefaces.model.FilterMeta;
import org.primefaces.model.LazyDataModel;
import org.primefaces.model.SortMeta;
import org.primefaces.model.SortOrder;
import org.primefaces.PrimeFaces;

@Named
@ViewScoped
public class DepartureBookingsController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final Logger LOGGER =
			Logger.getLogger(DepartureBookingsController.class.getName());
	private static final String SESSION_DEPARTURE =
			"booking.departure.selectedId";
	private static final String SESSION_STATUS = "booking.departure.status";
	private static final String SESSION_SEARCH = "booking.departure.search";
	private static final DateTimeFormatter DATE_TIME_FORMAT =
			DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
	private static final List<String> STATUS_CODES = List.of(
			IConstants.BOOKING_REQUESTED, IConstants.BOOKING_HOLDING,
			IConstants.BOOKING_PENDING, IConstants.BOOKING_CONFIRMED,
			IConstants.BOOKING_REJECTED, IConstants.BOOKING_CANCELLED,
			IConstants.BOOKING_EXPIRED);

	@EJB
	private BookingService bookingService;

	private Integer selectedDepartureId;
	private String selectedDepartureText;
	private String statusFilter;
	private String searchText;
	private boolean autoRefresh = true;
	private boolean initialized;
	private BookingView.DepartureSummary summary;
	private BookingView.DepartureBookingDetail selectedDetail;
	private LazyDataModel<BookingView.DepartureBookingRow> bookingModel;
	private long totalBookingCount;
	private long filteredBookingCount;
	private List<BookingView.PassengerExportRow> printPassengers =
			new ArrayList<>();
	private Integer printDepartureId;
	private String printStatus;
	private String printSearch;
	private BookingView.DepartureSummary printSummary;

	public void initialize() {
		if (initialized) {
			return;
		}
		initialized = true;
		if (!canView()) {
			addError(getCurrentUserId() == null
					? "Phiên làm việc đã hết hạn. Vui lòng đăng nhập lại."
					: "Bạn không có quyền thực hiện thao tác này.");
			return;
		}
		Map<String, Object> session = FacesContext.getCurrentInstance()
				.getExternalContext().getSessionMap();
		selectedDepartureId = toInteger(session.get(SESSION_DEPARTURE));
		statusFilter = stringValue(session.get(SESSION_STATUS));
		searchText = stringValue(session.get(SESSION_SEARCH));
		bookingModel = createLazyModel();
		if (selectedDepartureId != null) {
			refresh();
		}
	}

	public List<String> completeDepartures(String query) {
		try {
			List<BookingView.DepartureOption> options =
					bookingService.findOperatorDepartureSuggestions(
							query, getCurrentUserId());
			List<String> labels = new ArrayList<>();
			for (BookingView.DepartureOption option : options) {
				labels.add(departureLabel(option));
			}
			return labels;
		} catch (BusinessException e) {
			addError(e.getMessage());
			return List.of();
		}
	}

	public void selectDeparture(SelectEvent<String> event) {
		String label = event == null ? null : event.getObject();
		Integer departureId = parseDepartureId(label);
		if (departureId == null) {
			addError("Vui lòng chọn chuyến để xem danh sách.");
			return;
		}
		selectedDepartureId = departureId;
		selectedDepartureText = label;
		statusFilter = null;
		searchText = null;
		selectedDetail = null;
		rememberFilters();
		refresh();
	}

	public void refresh() {
		if (selectedDepartureId == null) {
			summary = null;
			totalBookingCount = 0;
			filteredBookingCount = 0;
			if (bookingModel != null) {
				bookingModel.setRowCount(0);
			}
			return;
		}
		try {
			summary = bookingService.findOperatorDepartureSummary(
					selectedDepartureId, getCurrentUserId());
			totalBookingCount = bookingService.countByDeparture(
					selectedDepartureId, null, null, getCurrentUserId());
			filteredBookingCount = bookingService.countByDeparture(
					selectedDepartureId, statusFilter, searchText,
					getCurrentUserId());
			if (bookingModel != null) {
				bookingModel.setRowCount((int) Math.min(Integer.MAX_VALUE,
						filteredBookingCount));
			}
			if (selectedDepartureText == null || selectedDepartureText.isEmpty()) {
				selectedDepartureText = summary.getTourName() + " · "
						+ summary.getStartAt().format(DATE_TIME_FORMAT)
						+ " [#" + summary.getDepartureId() + "]";
			}
			rememberFilters();
		} catch (BusinessException e) {
			summary = null;
			addError(e.getMessage());
		}
	}

	public void applySearch() {
		selectedDetail = null;
		refresh();
	}

	public void applyStatusFilter(String status) {
		statusFilter = status == null || status.isBlank() ? null : status;
		selectedDetail = null;
		refresh();
	}

	public void toggleAutoRefresh() {
		autoRefresh = !autoRefresh;
	}

	public void openDetails(Integer bookingId) {
		try {
			selectedDetail = bookingService.findDepartureBookingDetail(
					bookingId, selectedDepartureId, getCurrentUserId());
		} catch (BusinessException e) {
			selectedDetail = null;
			addError(e.getMessage());
		}
	}

	public void initializePassengerPrint() {
		printDepartureId = selectedDepartureId;
		printStatus = statusFilter;
		printSearch = searchText;
		if (!canView()) {
			addError(getCurrentUserId() == null
					? "Phiên làm việc đã hết hạn. Vui lòng đăng nhập lại."
					: "Bạn không có quyền thực hiện thao tác này.");
			return;
		}
		try {
			printSummary = bookingService.findOperatorDepartureSummary(
					printDepartureId, getCurrentUserId());
			printPassengers = bookingService.findDeparturePassengerExport(
					printDepartureId, printStatus, printSearch,
					getCurrentUserId());
			if (printPassengers.isEmpty()) {
				addError("Không thể xuất danh sách vì chuyến chưa có hành khách.");
			}
		} catch (BusinessException e) {
			addError(e.getMessage());
		}
	}

	public void exportExcel() {
		exportPassengers(false);
	}

	public void exportPdf() {
		exportPassengers(true);
	}

	private void exportPassengers(boolean pdf) {
		if (!canView()) {
			addError(getCurrentUserId() == null
					? "Phiên làm việc đã hết hạn. Vui lòng đăng nhập lại."
					: "Bạn không có quyền thực hiện thao tác này.");
			return;
		}
		if (selectedDepartureId == null) {
			addError("Vui lòng chọn chuyến để xem danh sách.");
			return;
		}
		try {
			BookingView.DepartureSummary departure =
					bookingService.findOperatorDepartureSummary(
							selectedDepartureId, getCurrentUserId());
			List<BookingView.PassengerExportRow> passengers =
					bookingService.findDeparturePassengerExport(
							selectedDepartureId, statusFilter, searchText,
							getCurrentUserId());
			if (passengers.isEmpty()) {
				addError("Không thể xuất danh sách vì chuyến chưa có hành khách.");
				return;
			}
			byte[] content = pdf
					? DeparturePassengerExportWriter.toPdf(departure, passengers)
					: DeparturePassengerExportWriter.toXlsx(departure, passengers);
			String extension = pdf ? "pdf" : "xlsx";
			String filename = "DanhSachHanhKhach_Chuyen-"
					+ selectedDepartureId + "." + extension;
			String encoded = URLEncoder.encode(filename,
					StandardCharsets.UTF_8).replace("+", "%20");
			FacesContext context = FacesContext.getCurrentInstance();
			context.getExternalContext().responseReset();
			context.getExternalContext().setResponseContentType(pdf
					? "application/pdf"
					: "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
			context.getExternalContext().setResponseHeader("Content-Disposition",
					"attachment; filename=\"" + filename
					+ "\"; filename*=UTF-8''" + encoded);
			context.getExternalContext().setResponseContentLength(content.length);
			context.getExternalContext().getResponseOutputStream()
					.write(content);
			context.responseComplete();
		} catch (BusinessException e) {
			addError(e.getMessage());
		} catch (IOException e) {
			LOGGER.log(Level.SEVERE,
					"Không thể xuất danh sách hành khách chuyến "
					+ selectedDepartureId + ".", e);
			addError("Không thể xuất danh sách hành khách. Vui lòng thử lại.");
		}
	}

	private LazyDataModel<BookingView.DepartureBookingRow> createLazyModel() {
		return new LazyDataModel<BookingView.DepartureBookingRow>() {

			private static final long serialVersionUID = 1L;

			@Override
			public int count(Map<String, FilterMeta> filterBy) {
				if (selectedDepartureId == null) {
					return 0;
				}
				long count = bookingService.countByDeparture(
						selectedDepartureId, statusFilter, searchText,
						getCurrentUserId());
				return (int) Math.min(Integer.MAX_VALUE, count);
			}

			@Override
			public List<BookingView.DepartureBookingRow> load(int first,
					int pageSize, Map<String, SortMeta> sortBy,
					Map<String, FilterMeta> filterBy) {
				if (selectedDepartureId == null) {
					return List.of();
				}
				String sortField = "bookingId";
				boolean ascending = false;
				if (sortBy != null && !sortBy.isEmpty()) {
					SortMeta sortMeta = sortBy.values().iterator().next();
					sortField = sortMeta.getField();
					ascending = sortMeta.getOrder() == SortOrder.ASCENDING;
				}
				return bookingService.findByDeparture(selectedDepartureId,
						statusFilter, searchText, first, pageSize, sortField,
						ascending, getCurrentUserId());
			}
		};
	}

	private void rememberFilters() {
		Map<String, Object> session = FacesContext.getCurrentInstance()
				.getExternalContext().getSessionMap();
		if (selectedDepartureId == null) {
			session.remove(SESSION_DEPARTURE);
		} else {
			session.put(SESSION_DEPARTURE, selectedDepartureId);
		}
		session.put(SESSION_STATUS, statusFilter);
		session.put(SESSION_SEARCH, searchText);
	}

	private boolean canView() {
		return getCurrentUserId() != null
				&& (IConstants.ROLE_OPERATOR.equals(getCurrentRole())
				|| IConstants.ROLE_ADMIN.equals(getCurrentRole()));
	}

	private String departureLabel(BookingView.DepartureOption option) {
		return option.getDisplayLabel() + " [#" + option.getDepartureId() + "]";
	}

	private Integer parseDepartureId(String label) {
		if (label == null) {
			return null;
		}
		int marker = label.lastIndexOf("[#");
		if (marker < 0 || !label.endsWith("]")) {
			return null;
		}
		try {
			return Integer.valueOf(label.substring(marker + 2,
					label.length() - 1));
		} catch (NumberFormatException e) {
			return null;
		}
	}

	private Integer toInteger(Object value) {
		if (value instanceof Number) {
			return ((Number) value).intValue();
		}
		if (value instanceof String) {
			try {
				return Integer.valueOf((String) value);
			} catch (NumberFormatException e) {
				return null;
			}
		}
		return null;
	}

	private String stringValue(Object value) {
		return value instanceof String ? (String) value : null;
	}

	public List<String> getStatusCodes() { return STATUS_CODES; }

	public List<SelectItem> getStatusFilterItems() {
		List<SelectItem> items = new ArrayList<>();
		items.add(new SelectItem("", "Tất cả trạng thái"));
		items.add(new SelectItem(IConstants.BOOKING_REQUESTED, "Yêu cầu"));
		items.add(new SelectItem(IConstants.BOOKING_HOLDING, "Giữ chỗ"));
		items.add(new SelectItem(IConstants.BOOKING_PENDING, "Chờ xác nhận"));
		items.add(new SelectItem(IConstants.BOOKING_CONFIRMED, "Đã xác nhận"));
		items.add(new SelectItem(IConstants.BOOKING_REJECTED, "Từ chối"));
		items.add(new SelectItem(IConstants.BOOKING_CANCELLED, "Đã hủy"));
		items.add(new SelectItem(IConstants.BOOKING_EXPIRED, "Hết hạn"));
		return items;
	}

	public String statusLabel(String status) {
		if (IConstants.BOOKING_REQUESTED.equals(status)) return "Yêu cầu";
		if (IConstants.BOOKING_HOLDING.equals(status)) return "Giữ chỗ";
		if (IConstants.BOOKING_PENDING.equals(status)) return "Chờ xác nhận";
		if (IConstants.BOOKING_CONFIRMED.equals(status)) return "Đã xác nhận";
		if (IConstants.BOOKING_REJECTED.equals(status)) return "Từ chối";
		if (IConstants.BOOKING_CANCELLED.equals(status)) return "Đã hủy";
		if (IConstants.BOOKING_EXPIRED.equals(status)) return "Hết hạn";
		return status;
	}

	public String statusStyleClass(String status) {
		if (IConstants.BOOKING_CONFIRMED.equals(status)) return "badge-success";
		if (IConstants.BOOKING_HOLDING.equals(status)
				|| IConstants.BOOKING_REQUESTED.equals(status)) {
			return "badge-warning";
		}
		if (IConstants.BOOKING_PENDING.equals(status)) return "badge-processing";
		if (IConstants.BOOKING_REJECTED.equals(status)
				|| IConstants.BOOKING_CANCELLED.equals(status)
				|| IConstants.BOOKING_EXPIRED.equals(status)) {
			return "badge-danger";
		}
		return "badge-muted";
	}

	public boolean isNoBookings() {
		return summary != null && totalBookingCount == 0;
	}

	public boolean isNoFilteredBookings() {
		return summary != null && totalBookingCount > 0
				&& filteredBookingCount == 0;
	}

	public boolean isOperator() {
		return IConstants.ROLE_OPERATOR.equals(getCurrentRole());
	}

	public String getFormattedStartAt() {
		return summary == null || summary.getStartAt() == null ? ""
				: summary.getStartAt().format(DATE_TIME_FORMAT);
	}

	public String getFormattedEndAt() {
		return summary == null || summary.getEndAt() == null ? ""
				: summary.getEndAt().format(DATE_TIME_FORMAT);
	}

	public String getFormattedPrintStartAt() {
		return printSummary == null || printSummary.getStartAt() == null ? ""
				: printSummary.getStartAt().format(DATE_TIME_FORMAT);
	}

	public void showUnavailableA4Notice() {
		FacesContext.getCurrentInstance().addMessage(null,
				new FacesMessage(FacesMessage.SEVERITY_WARN,
						UiMessageLocalizer.localize(
								"Chức năng xác nhận/từ chối đang chờ hoàn thiện A4."),
						null));
	}

	public Integer getSelectedDepartureId() { return selectedDepartureId; }
	public void setSelectedDepartureId(Integer value) {
		selectedDepartureId = value;
	}
	public String getSelectedDepartureText() { return selectedDepartureText; }
	public void setSelectedDepartureText(String value) {
		selectedDepartureText = value;
	}
	public String getStatusFilter() { return statusFilter; }
	public void setStatusFilter(String value) { statusFilter = value; }
	public String getSearchText() { return searchText; }
	public void setSearchText(String value) { searchText = value; }
	public boolean isAutoRefresh() { return autoRefresh; }
	public void setAutoRefresh(boolean value) { autoRefresh = value; }
	public BookingView.DepartureSummary getSummary() { return summary; }
	public BookingView.DepartureBookingDetail getSelectedDetail() {
		return selectedDetail;
	}
	public LazyDataModel<BookingView.DepartureBookingRow> getBookingModel() {
		return bookingModel;
	}
	public long getTotalBookingCount() { return totalBookingCount; }
	public long getFilteredBookingCount() { return filteredBookingCount; }
	public List<BookingView.PassengerExportRow> getPrintPassengers() {
		return printPassengers;
	}
	public Integer getPrintDepartureId() { return printDepartureId; }
	public void setPrintDepartureId(Integer value) { printDepartureId = value; }
	public String getPrintStatus() { return printStatus; }
	public void setPrintStatus(String value) { printStatus = value; }
	public String getPrintSearch() { return printSearch; }
	public void setPrintSearch(String value) { printSearch = value; }
	public BookingView.DepartureSummary getPrintSummary() {
		return printSummary;
	}
}
