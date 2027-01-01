//--------------------------- MAIN ---------------------------//
//  Filename	:	DepartureController.java
//  Purpose		:	Backing bean cua chuyến khởi hành
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.controller;

import com.antravel.catalog.service.VehicleService;
import com.antravel.common.BaseController;
import com.antravel.common.BusinessException;
import com.antravel.common.IConstants;
import com.antravel.entity.Departure;
import com.antravel.entity.DmVehicle;
import com.antravel.entity.Tour;
import com.antravel.tour.service.DepartureService;
import com.antravel.tour.service.TourService;
import com.antravel.tour.service.TourStatFilter;
import com.antravel.tour.service.TourStatService;
import com.antravel.tour.service.TripStat;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Backing bean cho danh sách và biểu mẫu chuyến khởi hành.
 * @author Project Team
 */
@Named
@ViewScoped
public class DepartureController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	private static final LocalTime DEFAULT_END_TIME = LocalTime.of(18, 0);
	private static final DateTimeFormatter DATE_FORMAT =
			DateTimeFormatter.ofPattern("dd/MM/yyyy");

	// Private variables ---------------------------------------------

	@EJB
	private DepartureService departureService;

	@EJB
	private TourService tourService;

	@EJB
	private VehicleService vehicleService;

	@EJB
	private TourStatService tourStatService;

	private List<TripStat> departureRows = new ArrayList<TripStat>();
	private List<Tour> availableTours = new ArrayList<Tour>();
	private List<DmVehicle> usableVehicleList = new ArrayList<DmVehicle>();
	private List<DmVehicle> vehicleList = new ArrayList<DmVehicle>();
	private Departure current = new Departure();
	private Integer expectedGuestCount;
	private Departure selectedDeparture;
	private String cancelReason;
	private boolean listInitialized;
	private boolean formInitialized;
	private boolean cancelDialogVisible;
	// Bộ lọc trên đường dẫn, mở từ thẻ số liệu của trang tổng quan
	private String filterView;
	private String filterTourId;
	private String filterFrom;
	private String filterTo;

	// Listeners -------------------------------------------------

	/**
	 * Tải các chuyến thuộc những tour đã duyệt của người dùng hiện tại.
	 */
	public void initializeList() {
		if (listInitialized) {
			return;
		}
		listInitialized = true;
		if (isFiltered() && !isFilterValid()) {
			addError("Bộ lọc trên đường dẫn không hợp lệ nên đang hiện tất cả "
					+ "chuyến.");
			clearFilter();
		}
		runAction(() -> {
			loadAvailableTours();
			loadDepartureRows();
		}, null);
	}

	/**
	 * Tải tour và phương tiện có thể chọn khi tạo chuyến.
	 */
	public void initializeForm() {
		if (formInitialized) {
			return;
		}
		formInitialized = true;
		runAction(() -> {
			loadAvailableTours();
			usableVehicleList = vehicleService.findUsable();
			vehicleList = new ArrayList<DmVehicle>(usableVehicleList);
			current = new Departure();
			if (!availableTours.isEmpty()) {
				current.setTourId(availableTours.get(0).getTourId());
				current.setAdultPrice(availableTours.get(0).getBasePrice());
			}
		}, null);
	}

	/**
	 * Cập nhật giá người lớn và ngày kết thúc theo tour đang chọn.
	 */
	public void onTourChange() {
		Tour tour = findSelectedTour();
		if (tour != null) {
			current.setAdultPrice(tour.getBasePrice());
			suggestEndAt();
		}
		refreshVehicleSuggestions();
	}

	// [LIÊN KẾT CHỨC NĂNG - LOAN] VehicleService lấy xe hoạt động;
	// DepartureService lọc trùng lịch và số ghế cho màn hình tạo chuyến.
	public void onStartAtChange() {
		suggestEndAt();
		refreshVehicleSuggestions();
	}

	public void refreshVehicleSuggestions() {
		runAction(this::applyVehicleSuggestions, null);
	}

	private void applyVehicleSuggestions() {
		usableVehicleList = vehicleService.findUsable();
		if (expectedGuestCount == null || expectedGuestCount <= 0) {
			vehicleList = new ArrayList<DmVehicle>(usableVehicleList);
		} else if (current.getStartAt() != null
				&& current.getEndAt() != null
				&& current.getEndAt().isAfter(current.getStartAt())) {
			vehicleList = departureService.findAvailableVehicles(
					current.getStartAt(), current.getEndAt(),
					expectedGuestCount);
		} else {
			vehicleList = usableVehicleList.stream()
					.filter(vehicle -> vehicle.getSeatCount() != null
							&& vehicle.getSeatCount() >= expectedGuestCount)
					.toList();
		}

		if (current.getVehicleId() != null
				&& vehicleList.stream().noneMatch(vehicle ->
						Objects.equals(vehicle.getVehicleId(),
								current.getVehicleId()))) {
			current.setVehicleId(null);
			addInfo("Xe đã chọn không còn phù hợp với số khách hoặc lịch. "
					+ "Vui lòng chọn lại.");
		}
	}

	/**
	 * Gợi ý thời gian kết thúc theo ngày đi và số ngày của tour, giữ lại giờ
	 * người dùng đã chọn.
	 */
	public void suggestEndAt() {
		Tour tour = findSelectedTour();
		if (tour == null || tour.getDurationDays() == null
				|| current.getStartAt() == null) {
			return;
		}
		LocalTime time = current.getEndAt() == null ? DEFAULT_END_TIME
				: current.getEndAt().toLocalTime();
		LocalDateTime endAt = current.getStartAt().toLocalDate()
				.plusDays(tour.getDurationDays() - 1L).atTime(time);
		current.setEndAt(endAt.isAfter(current.getStartAt()) ? endAt : null);
	}

	/**
	 * Tìm tour đang chọn trong danh sách tour được phép mở chuyến.
	 * @return Tour đang chọn hoặc null
	 */
	private Tour findSelectedTour() {
		for (Tour tour : availableTours) {
			if (Objects.equals(tour.getTourId(), current.getTourId())) {
				return tour;
			}
		}
		return null;
	}

	/**
	 * @return Số ngày của tour đang chọn, 0 nếu chưa chọn
	 */
	public int getSelectedDurationDays() {
		Tour tour = findSelectedTour();
		return tour == null || tour.getDurationDays() == null
				? 0 : tour.getDurationDays();
	}

	/**
	 * Lưu chuyến mới cho tour đã chọn.
	 * @return Outcome về danh sách nếu tạo thành công
	 */
	public String actionSave() {
		if (runAction(() -> departureService.createDeparture(current,
				getCurrentUserId(), expectedGuestCount),
				"Đã tạo chuyến khởi hành.")) {
			FacesContext.getCurrentInstance().getExternalContext()
					.getFlash().setKeepMessages(true);
			return "TR_DSChuyen?faces-redirect=true";
		}
		return null;
	}

	/**
	 * Mở xác nhận hủy chuyến.
	 * @param row Chuyến được chọn
	 */
	public void prepareCancel(TripStat row) {
		if (row == null || row.getDeparture() == null) {
			addError("Không tìm thấy chuyến cần hủy.");
			return;
		}
		selectedDeparture = row.getDeparture();
		cancelReason = "";
		cancelDialogVisible = true;
	}

	/**
	 * Hủy chuyến và xử lý các đơn còn hiệu lực.
	 */
	public void confirmCancel() {
		if (selectedDeparture == null
				|| selectedDeparture.getDepartureId() == null) {
			addError("Không tìm thấy chuyến cần hủy.");
			return;
		}
		Integer departureId = selectedDeparture.getDepartureId();
		boolean completed = runAction(() -> departureService.cancelDeparture(
				departureId, getCurrentUserId(), cancelReason),
				"Đã hủy chuyến và xử lý thông báo cho khách.");
		if (!completed && IConstants.DEPARTURE_SCHEDULED.equals(
				departureService.findDeparture(departureId).getStatus())) {
			// Chưa hủy được, giữ hộp thoại để người dùng sửa lý do
			return;
		}
		cancelDialogVisible = false;
		selectedDeparture = null;
		cancelReason = null;
		runAction(this::loadDepartureRows, null);
	}

	/**
	 * Đóng hộp thoại hủy chuyến.
	 */
	public void cancelDialog() {
		cancelDialogVisible = false;
		selectedDeparture = null;
		cancelReason = null;
	}

	// Methods ---------------------------------------------------

	private void loadDepartureRows() {
		departureRows = tourStatService.findTripSeats(getCurrentUserId(),
				isFiltered() ? buildFilter() : TourStatFilter.all());
	}

	private TourStatFilter buildFilter() {
		return TourStatFilter.ofView(filterView,
				isBlank(filterTourId) ? null : Integer.valueOf(filterTourId),
				isBlank(filterFrom) ? null : LocalDate.parse(filterFrom),
				isBlank(filterTo) ? null : LocalDate.parse(filterTo));
	}

	private boolean isFilterValid() {
		try {
			buildFilter();
			return true;
		} catch (BusinessException | NumberFormatException
				| DateTimeParseException exception) {
			return false;
		}
	}

	private void clearFilter() {
		filterView = null;
		filterTourId = null;
		filterFrom = null;
		filterTo = null;
	}

	private static boolean isBlank(String value) {
		return value == null || value.trim().isEmpty();
	}

	/**
	 * Chỉ lấy các tour đã duyệt thuộc người dùng hiện tại.
	 */
	private void loadAvailableTours() {
		availableTours = new ArrayList<Tour>();
		if (IConstants.ROLE_ADMIN.equals(getCurrentRole())) {
			return;
		}
		for (Tour tour : tourService.findToursOf(getCurrentUserId())) {
			if (IConstants.TOUR_APPROVED.equals(tour.getStatus())
					&& tour.getPendingAction() == null) {
				availableTours.add(tour);
			}
		}
	}

	/**
	 * Hiển thị nhãn tiếng Việt cho trạng thái chuyến.
	 * @param status Trạng thái chuyến lưu trong cơ sở dữ liệu
	 * @return Nhãn tiếng Việt
	 */
	public String statusLabel(String status) {
		if (IConstants.DEPARTURE_SCHEDULED.equals(status)) {
			return "Đang lên lịch";
		}
		if (IConstants.DEPARTURE_RUNNING.equals(status)) {
			return "Đang chạy";
		}
		if (IConstants.DEPARTURE_FINISHED.equals(status)) {
			return "Đã kết thúc";
		}
		if (IConstants.DEPARTURE_CANCELLED.equals(status)) {
			return "Đã hủy";
		}
		return status == null ? "" : status;
	}

	/**
	 * Tạo nhãn phương tiện cho danh sách chọn.
	 * @param vehicle Phương tiện
	 * @return Tên và biển số xe
	 */
	public String vehicleLabel(DmVehicle vehicle) {
		if (vehicle == null) {
			return "";
		}
		return vehicle.getVehicleName() + " - " + vehicle.getPlateNumber()
				+ " (" + vehicle.getSeatCount() + " chỗ · Ưu tiên "
				+ (vehicle.getPriority() == null ? 0 : vehicle.getPriority())
				+ "/5)";
	}

	public String getVehicleSuggestionHint() {
		if (expectedGuestCount == null || expectedGuestCount <= 0) {
			return "Nhập số khách dự kiến để lọc xe đủ chỗ. Xe được sắp theo "
					+ "mức ưu tiên từ cao xuống thấp.";
		}
		if (current.getStartAt() == null || current.getEndAt() == null) {
			return "Danh sách đã lọc theo số khách; nhập đủ thời gian để kiểm "
					+ "tra trùng lịch.";
		}
		if (!current.getEndAt().isAfter(current.getStartAt())) {
			return "Thời gian kết thúc phải sau thời gian khởi hành.";
		}
		if (vehicleList.isEmpty()) {
			return "Không có xe vừa đủ chỗ vừa trống lịch trong khoảng thời "
					+ "gian này. Hãy đổi thời gian hoặc số khách dự kiến.";
		}
		return "Đã lọc xe đủ " + expectedGuestCount
				+ " chỗ và không trùng lịch; xe ưu tiên cao được xếp trước.";
	}

	// Getters and Setters ----------------------------------------

	/**
	 * @return Các chuyến thuộc tour của người dùng
	 */
	public List<TripStat> getDepartureRows() {
		return departureRows;
	}

	/**
	 * @return Tour đã duyệt của người dùng
	 */
	public List<Tour> getAvailableTours() {
		return availableTours;
	}

	/**
	 * @return Phương tiện đang hoạt động
	 */
	public List<DmVehicle> getVehicleList() {
		return vehicleList;
	}

	public List<DmVehicle> getUsableVehicleList() {
		return usableVehicleList;
	}

	public Integer getExpectedGuestCount() {
		return expectedGuestCount;
	}

	public void setExpectedGuestCount(Integer expectedGuestCount) {
		this.expectedGuestCount = expectedGuestCount;
	}

	/**
	 * @return Chuyến đang được tạo
	 */
	public Departure getCurrent() {
		return current;
	}

	/**
	 * @return Chuyến được chọn để hủy
	 */
	public Departure getSelectedDeparture() {
		return selectedDeparture;
	}

	/**
	 * @return Lý do hủy chuyến
	 */
	public String getCancelReason() {
		return cancelReason;
	}

	/**
	 * Gán lý do hủy do người tạo nhập.
	 * @param cancelReason Lý do hủy
	 */
	public void setCancelReason(String cancelReason) {
		this.cancelReason = cancelReason;
	}

	/**
	 * @return true nếu hộp thoại xác nhận hủy đang mở
	 */
	public boolean isCancelDialogVisible() {
		return cancelDialogVisible;
	}

	/**
	 * @return true nếu trang được mở với bộ lọc
	 */
	public boolean isFiltered() {
		return !isBlank(filterView) || !isBlank(filterTourId)
				|| !isBlank(filterFrom) || !isBlank(filterTo);
	}

	/**
	 * @return Mô tả bộ lọc và số liệu tương ứng trên trang tổng quan
	 */
	public String getFilterLabel() {
		String count = TourText.get("departure.filter.count",
				departureRows.size());
		if (!isBlank(filterTourId) && !departureRows.isEmpty()) {
			count += " · " + departureRows.get(0).getTourName();
		}
		if (TourStatFilter.VIEW_UPCOMING.equals(filterView)) {
			return TourText.get("departure.filter.upcoming") + " · " + count;
		}
		String label = TourText.get(
				TourStatFilter.VIEW_CHECKIN.equals(filterView)
						? "departure.filter.checkin"
						: "departure.filter.between",
				LocalDate.parse(filterFrom).format(DATE_FORMAT),
				LocalDate.parse(filterTo).format(DATE_FORMAT))
				+ " · " + count;
		if (!TourStatFilter.VIEW_CHECKIN.equals(filterView)) {
			int sold = departureRows.stream()
					.mapToInt(TripStat::getSoldCount).sum();
			int free = departureRows.stream()
					.mapToInt(TripStat::getFreeCount).sum();
			label += " · " + TourText.get("stat.seatsSold", sold,
					sold + free);
		}
		return label;
	}

	public String getFilterView() {
		return filterView;
	}

	public void setFilterView(String filterView) {
		this.filterView = filterView;
	}

	public String getFilterTourId() {
		return filterTourId;
	}

	public void setFilterTourId(String filterTourId) {
		this.filterTourId = filterTourId;
	}

	public String getFilterFrom() {
		return filterFrom;
	}

	public void setFilterFrom(String filterFrom) {
		this.filterFrom = filterFrom;
	}

	public String getFilterTo() {
		return filterTo;
	}

	public void setFilterTo(String filterTo) {
		this.filterTo = filterTo;
	}
}
