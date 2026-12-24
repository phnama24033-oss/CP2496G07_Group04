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

import com.antravel.booking.service.BookingService;
import com.antravel.booking.service.BookingView;
import com.antravel.catalog.service.VehicleService;
import com.antravel.common.BaseController;
import com.antravel.common.IConstants;
import com.antravel.entity.Departure;
import com.antravel.entity.DmVehicle;
import com.antravel.entity.Tour;
import com.antravel.tour.service.DepartureService;
import com.antravel.tour.service.TourService;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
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

	// Private variables ---------------------------------------------

	@EJB
	private DepartureService departureService;

	@EJB
	private TourService tourService;

	@EJB
	private VehicleService vehicleService;

	@EJB
	private BookingService bookingService;

	private List<DepartureRow> departureRows = new ArrayList<DepartureRow>();
	private List<Tour> availableTours = new ArrayList<Tour>();
	private List<DmVehicle> vehicleList = new ArrayList<DmVehicle>();
	private Departure current = new Departure();
	private Departure selectedDeparture;
	private String cancelReason;
	private boolean listInitialized;
	private boolean formInitialized;
	private boolean cancelDialogVisible;

	// Listeners -------------------------------------------------

	/**
	 * Tải các chuyến thuộc những tour đã duyệt của người dùng hiện tại.
	 */
	public void initializeList() {
		if (listInitialized) {
			return;
		}
		listInitialized = true;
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
			vehicleList = vehicleService.findUsable();
			current = new Departure();
			if (!availableTours.isEmpty()) {
				current.setTourId(availableTours.get(0).getTourId());
				current.setAdultPrice(availableTours.get(0).getBasePrice());
			}
		}, null);
	}

	/**
	 * Mở biểu mẫu tạo chuyến khởi hành.
	 * @return Outcome của trang tạo chuyến
	 */
	public String openNew() {
		return "UI_TR_CNChuyen?faces-redirect=true";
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
				getCurrentUserId()), "Đã tạo chuyến khởi hành.")) {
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
	public void prepareCancel(DepartureRow row) {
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

	/**
	 * Tải danh sách tour được duyệt và chuyến của từng tour.
	 */
	private void loadDepartureRows() {
		departureRows = new ArrayList<DepartureRow>();
		boolean admin = IConstants.ROLE_ADMIN.equals(getCurrentRole());
		for (Tour tour : admin
				? tourService.findAllToursForAdmin(getCurrentUserId())
				: tourService.findToursForOperation(getCurrentUserId())) {
			for (Departure departure
					: departureService.findDepartures(tour.getTourId())) {
				BookingView.DepartureSummary summary =
						bookingService.findTourCreatorDepartureSummary(
								departure.getDepartureId(),
								getCurrentUserId());
				departureRows.add(new DepartureRow(departure,
						tour.getTourName(), summary.getSoldCount(),
						summary.getFreeCount()));
			}
		}
		departureRows.sort(Comparator.comparing(
				row -> row.getDeparture().getStartAt()));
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
				+ " (" + vehicle.getSeatCount() + " chỗ)";
	}

	// Getters and Setters ----------------------------------------

	/**
	 * @return Các chuyến thuộc tour của người dùng
	 */
	public List<DepartureRow> getDepartureRows() {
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
	 * Dòng hiển thị chuyến và số chỗ.
	 */
	public static final class DepartureRow implements Serializable {

		private static final long serialVersionUID = 1L;
		private final Departure departure;
		private final String tourName;
		private final int soldCount;
		private final int freeCount;

		/**
		 * Tạo dòng dữ liệu cho bảng chuyến.
		 * @param departure Chuyến
		 * @param tourName Tên tour
		 * @param soldCount Số chỗ đã bán
		 * @param freeCount Số chỗ còn
		 */
		public DepartureRow(Departure departure, String tourName,
				int soldCount, int freeCount) {
			this.departure = departure;
			this.tourName = tourName;
			this.soldCount = soldCount;
			this.freeCount = freeCount;
		}

		/**
		 * @return Chuyến trong dòng
		 */
		public Departure getDeparture() {
			return departure;
		}

		/**
		 * @return Tên tour
		 */
		public String getTourName() {
			return tourName;
		}

		/**
		 * @return Số chỗ đã bán
		 */
		public int getSoldCount() {
			return soldCount;
		}

		/**
		 * @return Số chỗ còn lại
		 */
		public int getFreeCount() {
			return freeCount;
		}
	}
}
