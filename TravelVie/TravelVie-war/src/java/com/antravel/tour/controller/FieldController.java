//--------------------------- MAIN ---------------------------//
//  Filename	:	FieldController.java
//  Purpose		:	Backing bean cua thực hiện tour tại hiện trường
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
import com.antravel.common.BusinessException;
import com.antravel.common.BaseController;
import com.antravel.common.IConstants;
import com.antravel.catalog.service.PlaceService;
import com.antravel.entity.Attendance;
import com.antravel.entity.Departure;
import com.antravel.entity.DmPlace;
import com.antravel.entity.Notification;
import com.antravel.entity.Passenger;
import com.antravel.entity.StopCheckin;
import com.antravel.entity.Tour;
import com.antravel.entity.TourStop;
import com.antravel.entity.TripLocation;
import com.antravel.support.service.NoticeService;
import com.antravel.tour.service.DepartureService;
import com.antravel.tour.service.FieldService;
import com.antravel.tour.service.RosterService;
import com.antravel.tour.service.TourService;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import org.primefaces.PrimeFaces;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Backing bean: Thực hiện tour tại hiện trường và theo dõi.
 * @author Project Team
 */
@Named
@ViewScoped
public class FieldController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private FieldService fieldService;

	@EJB
	private DepartureService departureService;

	@EJB
	private RosterService rosterService;

	@EJB
	private TourService tourService;

	@EJB
	private PlaceService placeService;

	@EJB
	private BookingService bookingService;

	@EJB
	private NoticeService noticeService;

	private List<DepartureOption> departureOptions =
			new ArrayList<DepartureOption>();
	private List<StopRow> stopRows = new ArrayList<StopRow>();
	private List<PassengerRow> passengerRows =
			new ArrayList<PassengerRow>();
	private String mapJson;
	private String latestLocation;
	private List<DashboardRow> dashboardRows =
			new ArrayList<DashboardRow>();
	private List<CustomerTripRow> customerTrips =
			new ArrayList<CustomerTripRow>();
	private List<Notification> tripNotices = new ArrayList<Notification>();
	private Integer selectedDepartureId;
	private Integer selectedStopId;
	private Departure currentDeparture;
	private String selectedNoticeType = IConstants.NOTICE_DELAY;
	private String noticeContent;
	private Integer selectedCustomerDepartureId;
	private boolean fieldInitialized;
	private boolean dashboardInitialized;
	private boolean customerInitialized;

	private static final DateTimeFormatter DATE_TIME_FORMAT =
			DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");

	// Constructors -------------------------------------------------

	public FieldController() {
	}


	// Listeners -------------------------------------------------

	/**
	 * Tải các chuyến được phân công cho hướng dẫn viên hiện tại.
	 */
	public void initializeField() {
		if (fieldInitialized) {
			return;
		}
		fieldInitialized = true;
		runAction(() -> {
			loadDepartureOptions();
			if (!departureOptions.isEmpty()) {
				DepartureOption running = departureOptions.stream()
						.filter(option -> IConstants.DEPARTURE_RUNNING.equals(
								option.getDeparture().getStatus()))
						.findFirst().orElse(departureOptions.get(0));
				selectedDepartureId = running.getDepartureId();
				loadFieldData();
			}
		}, null);
	}

	/**
	 * Tải dashboard chuyến đang chạy thuộc tour của người tạo.
	 */
	public void initializeDashboard() {
		if (dashboardInitialized) {
			return;
		}
		dashboardInitialized = true;
		runAction(this::loadDashboard, null);
	}

	/**
	 * Tải các chuyến đang chạy của khách hàng hiện tại.
	 */
	public void initializeCustomerTracking() {
		if (customerInitialized) {
			return;
		}
		customerInitialized = true;
		runAction(this::loadCustomerTrips, null);
	}

	/**
	 * Tải dữ liệu khi hướng dẫn viên chọn chuyến khác.
	 */
	public void onDepartureChange() {
		runAction(this::loadFieldData, null);
	}

	/**
	 * Tải điểm danh khi chọn điểm dừng khác.
	 */
	public void onStopChange() {
		runAction(this::loadPassengerRows, null);
	}

	/**
	 * Bắt đầu chuyến đã được phân công.
	 */
	public void actionStartTour() {
		if (selectedDepartureId == null) {
			addError("Vui lòng chọn chuyến cần bắt đầu.");
			return;
		}
		if (runAction(() -> fieldService.startTour(selectedDepartureId,
				getCurrentUserId()), "Đã bắt đầu tour và thông báo cho khách.")) {
			runAction(this::loadFieldData, null);
		}
	}

	/**
	 * Kết thúc chuyến đang chạy.
	 */
	public void actionFinishTour() {
		if (selectedDepartureId == null) {
			addError("Vui lòng chọn chuyến cần kết thúc.");
			return;
		}
		if (runAction(() -> fieldService.finishTour(selectedDepartureId,
				getCurrentUserId()), "Đã kết thúc tour và gửi lời mời đánh giá.")) {
			runAction(this::loadFieldData, null);
		}
	}

	/**
	 * Ghi vị trí GPS hiện tại của hướng dẫn viên.
	 */
	public void actionRecordLocation() {
		if (selectedDepartureId == null) {
			addError("Vui lòng chọn chuyến đang chạy.");
			return;
		}
		if (runAction(() -> fieldService.recordLocation(selectedDepartureId,
				getCurrentUserId(), requestCoordinate("latitude"),
				requestCoordinate("longitude")),
				"Đã cập nhật vị trí GPS.")) {
			runAction(this::loadFieldData, null);
		}
	}

	/**
	 * Nhận vị trí gửi tự động, không hiện thông báo mỗi lần. Khi máy chủ từ
	 * chối, trình duyệt được báo để ngừng gửi.
	 */
	public void actionStreamLocation() {
		boolean saved = selectedDepartureId != null
				&& runAction(() -> fieldService.recordLocation(
						selectedDepartureId, getCurrentUserId(),
						requestCoordinate("latitude"),
						requestCoordinate("longitude")), null);
		PrimeFaces.current().ajax().addCallbackParam("gpsSaved", saved);
		runAction(this::loadFieldData, null);
	}

	/**
	 * Check-in điểm dừng, lấy GPS nếu trình duyệt cho phép.
	 */
	public void actionCheckIn() {
		if (selectedDepartureId == null || selectedStopId == null) {
			addError("Vui lòng chọn chuyến và điểm dừng cần check-in.");
			return;
		}
		if (runAction(() -> fieldService.checkIn(selectedDepartureId,
				selectedStopId, getCurrentUserId(),
				requestCoordinate("latitude"),
				requestCoordinate("longitude"), null),
				"Đã check-in điểm dừng.")) {
			runAction(this::loadFieldData, null);
		}
	}

	/**
	 * Gửi thông báo của hướng dẫn viên đến khách trong chuyến.
	 */
	public void actionReportChange() {
		if (selectedDepartureId == null) {
			addError("Vui lòng chọn chuyến cần gửi thông báo.");
			return;
		}
		if (runAction(() -> fieldService.reportChange(selectedDepartureId,
				getCurrentUserId(), selectedNoticeType, noticeContent),
				"Đã gửi thông báo cho khách.")) {
			noticeContent = null;
		}
	}

	/**
	 * Lưu điểm danh của hành khách tại điểm dừng hiện chọn.
	 * @param row Dòng hành khách
	 */
	public void actionMarkAttendance(PassengerRow row) {
		if (row == null || selectedDepartureId == null
				|| selectedStopId == null) {
			addError("Không tìm thấy hành khách hoặc điểm dừng.");
			return;
		}
		if (runAction(() -> fieldService.markAttendance(selectedDepartureId,
				row.getPassenger().getPassengerId(), selectedStopId,
				row.isPresent(), getCurrentUserId()),
				"Đã lưu điểm danh hành khách.")) {
			runAction(this::loadPassengerRows, null);
		}
	}

	/**
	 * Mở chi tiết theo dõi chuyến của khách.
	 * @param row Chuyến được chọn
	 */
	public void selectCustomerTrip(CustomerTripRow row) {
		if (row != null && row.getDeparture() != null) {
			selectedCustomerDepartureId =
					row.getDeparture().getDepartureId();
		}
	}

	/**
	 * Cập nhật dữ liệu đang chạy cho màn hình khách hàng.
	 */
	public void refreshCustomerTracking() {
		runAction(this::loadCustomerTrips, null);
	}

	/**
	 * Cập nhật dashboard chuyến đang chạy.
	 */
	public void refreshDashboard() {
		runAction(this::loadDashboard, null);
	}

	// Methods ---------------------------------------------------

	/**
	 * Tải chuyến đang lên lịch hoặc đang chạy mà hướng dẫn viên được giao.
	 */
	private void loadDepartureOptions() {
		departureOptions = new ArrayList<DepartureOption>();
		Integer guideId = getCurrentUserId();
		for (Departure departure : rosterService.findSchedule(
				guideId, guideId)) {
			if (!IConstants.DEPARTURE_SCHEDULED.equals(departure.getStatus())
					&& !IConstants.DEPARTURE_RUNNING.equals(
							departure.getStatus())) {
				continue;
			}
			Tour tour = tourService.findTour(departure.getTourId());
			departureOptions.add(new DepartureOption(departure,
					tour == null ? "Tour #" + departure.getTourId()
							: tour.getTourName()));
		}
	}

	/**
	 * Tải điểm dừng, tiến độ, GPS và điểm danh của chuyến đang chọn.
	 */
	private void loadFieldData() {
		stopRows = new ArrayList<StopRow>();
		passengerRows = new ArrayList<PassengerRow>();
		mapJson = null;
		latestLocation = null;
		if (selectedDepartureId == null) {
			currentDeparture = null;
			selectedStopId = null;
			return;
		}
		currentDeparture = departureService.findDeparture(
				selectedDepartureId);
		Tour tour = tourService.findTour(currentDeparture.getTourId());
		Map<Integer, StopCheckin> checkins = new HashMap<Integer, StopCheckin>();
		for (StopCheckin checkin : fieldService.findCheckins(
				selectedDepartureId, getCurrentUserId())) {
			checkins.put(checkin.getStopId(), checkin);
		}
		TourMapData map = new TourMapData();
		for (TourStop stop : tourService.findStops(currentDeparture.getTourId())) {
			DmPlace place = placeService.find(stop.getPlaceId());
			map.addStop(stop, place, checkins.get(stop.getStopId()));
			stopRows.add(new StopRow(stop,
					place == null ? "Địa điểm #" + stop.getPlaceId()
							: place.getPlaceName(),
					checkins.get(stop.getStopId())));
		}
		if (selectedStopId == null || stopRows.stream().noneMatch(row ->
				Objects.equals(row.getStop().getStopId(), selectedStopId))) {
			selectedStopId = stopRows.isEmpty()
					? null : stopRows.get(0).getStop().getStopId();
		}
		List<TripLocation> track = fieldService.findTrack(
				selectedDepartureId, getCurrentUserId());
		mapJson = map.toJson(track);
		latestLocation = TourMapData.latestLabel(track);
		loadPassengerRows();
	}

	/**
	 * Tải khách đã xác nhận đặt chuyến và trạng thái điểm danh.
	 */
	private void loadPassengerRows() {
		passengerRows = new ArrayList<PassengerRow>();
		if (selectedDepartureId == null || selectedStopId == null) {
			return;
		}
		Map<Integer, Attendance> attendanceByPassenger =
				new HashMap<Integer, Attendance>();
		for (Attendance attendance : fieldService.findAttendance(
				selectedDepartureId, selectedStopId, getCurrentUserId())) {
			attendanceByPassenger.put(attendance.getPassengerId(), attendance);
		}
		for (Passenger passenger : bookingService.findPassengers(
				selectedDepartureId)) {
			Attendance attendance = attendanceByPassenger.get(
					passenger.getPassengerId());
			passengerRows.add(new PassengerRow(passenger,
					attendance != null && Boolean.TRUE.equals(
							attendance.getIsPresent())));
		}
	}

	/**
	 * Tải chuyến chạy và dữ liệu tiến độ cho dashboard người tạo.
	 */
	private void loadDashboard() {
		dashboardRows = new ArrayList<DashboardRow>();
		for (Departure departure : fieldService.findRunning(
				getCurrentUserId())) {
			Tour tour = tourService.findTour(departure.getTourId());
			List<TourStop> stops = tourService.findStops(
					departure.getTourId());
			List<StopCheckin> checkins = fieldService.findCheckins(
					departure.getDepartureId(), getCurrentUserId());
			List<TripLocation> track = fieldService.findTrack(
					departure.getDepartureId(), getCurrentUserId());
			TourStop nextStop = findNextStop(stops, checkins);
			DmPlace nextPlace = nextStop == null ? null
					: placeService.find(nextStop.getPlaceId());
			dashboardRows.add(new DashboardRow(departure,
					tour == null ? "Tour #" + departure.getTourId()
							: tour.getTourName(),
					stops.size(), checkins,
					buildMapJson(stops, checkins, track),
					TourMapData.latestLabel(track),
					nextPlace == null ? null : nextPlace.getPlaceName(),
					overdueMinutes(departure, nextStop)));
		}
	}

	/**
	 * Điểm dừng kế tiếp: điểm đầu tiên sau điểm xa nhất đã check-in.
	 * @param stops Điểm dừng theo thứ tự lịch trình
	 * @param checkins Các check-in
	 * @return Điểm dừng kế tiếp, null nếu đã đi hết
	 */
	private TourStop findNextStop(List<TourStop> stops,
			List<StopCheckin> checkins) {
		TourStop next = stops.isEmpty() ? null : stops.get(0);
		for (int i = 0; i < stops.size(); i++) {
			Integer stopId = stops.get(i).getStopId();
			if (checkins.stream().anyMatch(checkin ->
					Objects.equals(checkin.getStopId(), stopId))) {
				next = i + 1 < stops.size() ? stops.get(i + 1) : null;
			}
		}
		return next;
	}

	/**
	 * Số phút đã quá giờ dự kiến của điểm dừng chưa check-in.
	 * @param departure Chuyến đang chạy
	 * @param stop Điểm dừng kế tiếp
	 * @return Số phút quá giờ, 0 nếu chưa quá giờ hoặc không có giờ dự kiến
	 */
	private long overdueMinutes(Departure departure, TourStop stop) {
		if (stop == null || stop.getPlannedTime() == null) {
			return 0;
		}
		LocalDateTime planned = departure.getStartAt().toLocalDate()
				.plusDays(stop.getDayNumber() - 1L)
				.atTime(stop.getPlannedTime());
		return Math.max(0, Duration.between(planned,
				LocalDateTime.now(BUSINESS_ZONE)).toMinutes());
	}

	/**
	 * Tạo JSON bản đồ từ điểm dừng, check-in và đường GPS.
	 * @param stops Điểm dừng
	 * @param checkins Các check-in
	 * @param track Đường GPS
	 * @return Chuỗi JSON
	 */
	private String buildMapJson(List<TourStop> stops,
			List<StopCheckin> checkins, List<TripLocation> track) {
		TourMapData map = new TourMapData();
		for (TourStop stop : stops) {
			map.addStop(stop, placeService.find(stop.getPlaceId()),
					checkins.stream().filter(checkin -> Objects.equals(
							checkin.getStopId(), stop.getStopId()))
							.findFirst().orElse(null));
		}
		return map.toJson(track);
	}

	/**
	 * Tải chuyến đang chạy của khách kèm tiến độ, bản đồ và thông báo.
	 */
	private void loadCustomerTrips() {
		customerTrips = new ArrayList<CustomerTripRow>();
		Integer customerId = getCurrentUserId();
		tripNotices = noticeService.findTripNotifications(customerId, 30);
		for (Departure departure
				: departureService.findRunningTrips(customerId)) {
			Tour tour = tourService.findTour(departure.getTourId());
			List<TourStop> stops = tourService.findStops(
					departure.getTourId());
			List<StopCheckin> checkins = fieldService.findCustomerCheckins(
					departure.getDepartureId(), customerId);
			List<TripLocation> track = fieldService.findCustomerTrack(
					departure.getDepartureId(), customerId);
			List<Notification> notices =
					noticeService.findDepartureNotifications(
							departure.getDepartureId(), customerId, 20);
			customerTrips.add(new CustomerTripRow(departure,
					tour == null ? "Tour #" + departure.getTourId()
							: tour.getTourName(),
					stops.size(), checkins,
					buildMapJson(stops, checkins, track),
					TourMapData.latestLabel(track), notices));
		}
		if (selectedCustomerDepartureId == null
				|| customerTrips.stream().noneMatch(row ->
						Objects.equals(row.getDeparture().getDepartureId(),
								selectedCustomerDepartureId))) {
			selectedCustomerDepartureId = customerTrips.isEmpty() ? null
					: customerTrips.get(0).getDeparture().getDepartureId();
		}
	}

	/**
	 * Đọc một tọa độ do trình duyệt gửi về.
	 * @param name Tên tham số
	 * @return Tọa độ hoặc null nếu không gửi
	 */
	private BigDecimal requestCoordinate(String name) {
		String value = FacesContext.getCurrentInstance().getExternalContext()
				.getRequestParameterMap().get(name);
		if (value == null || value.trim().isEmpty()) {
			return null;
		}
		try {
			return new BigDecimal(value);
		} catch (NumberFormatException exception) {
			throw new BusinessException("Tọa độ GPS không hợp lệ.");
		}
	}

	/**
	 * Định dạng thời điểm chuyến.
	 * @param value Thời điểm
	 * @return Chuỗi thời gian tiếng Việt
	 */
	public String formatDateTime(java.time.LocalDateTime value) {
		return value == null ? "" : value.format(DATE_TIME_FORMAT);
	}

	/**
	 * Tính phần trăm tiến độ điểm dừng.
	 * @param checked Số điểm đã hoàn thành
	 * @param total Tổng số điểm
	 * @return Phần trăm tiến độ
	 */
	public int progressPercent(int checked, int total) {
		return total <= 0 ? 0
				: Math.max(0, Math.min(100, checked * 100 / total));
	}

	/**
	 * Hiển thị nhãn tiếng Việt cho trạng thái chuyến.
	 * @param status Trạng thái chuyến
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
	 * Hiển thị nhãn tiếng Việt cho loại thông báo.
	 * @param type Mã loại thông báo
	 * @return Nhãn thông báo
	 */
	public String noticeTypeLabel(String type) {
		if (IConstants.NOTICE_DELAY.equals(type)) {
			return "Trễ lịch trình";
		}
		if (IConstants.NOTICE_SCHEDULE_CHANGE.equals(type)) {
			return "Đổi lịch";
		}
		if (IConstants.NOTICE_WEATHER.equals(type)) {
			return "Thời tiết";
		}
		if (IConstants.NOTICE_EMERGENCY.equals(type)) {
			return "Khẩn cấp";
		}
		if (IConstants.NOTICE_CANCEL.equals(type)
				|| IConstants.NOTICE_BOOKING_INFO.equals(type)) {
			return "Đơn đặt tour";
		}
		if (IConstants.NOTICE_REVIEW_REMINDER.equals(type)) {
			return "Đánh giá";
		}
		return "Thông tin";
	}

	/**
	 * @return Các chuyến được phân công cho hướng dẫn viên
	 */
	public List<DepartureOption> getDepartureOptions() {
		return departureOptions;
	}

	/**
	 * @return Điểm dừng và trạng thái check-in
	 */
	public List<StopRow> getStopRows() {
		return stopRows;
	}

	/**
	 * @return Hành khách của điểm dừng đang chọn
	 */
	public List<PassengerRow> getPassengerRows() {
		return passengerRows;
	}

	public String getMapJson() {
		return mapJson;
	}

	public String getLatestLocation() {
		return latestLocation;
	}

	/**
	 * @return Các chuyến đang chạy của người tạo
	 */
	public List<DashboardRow> getDashboardRows() {
		return dashboardRows;
	}

	/**
	 * @return Các chuyến đang chạy khách đã đặt
	 */
	public List<CustomerTripRow> getCustomerTrips() {
		return customerTrips;
	}

	/**
	 * @return Chuyến đang chọn trong màn hình theo dõi của khách
	 */
	public List<Notification> getTripNotices() {
		return tripNotices;
	}

	public CustomerTripRow getSelectedCustomerTrip() {
		for (CustomerTripRow row : customerTrips) {
			if (Objects.equals(row.getDeparture().getDepartureId(),
					selectedCustomerDepartureId)) {
				return row;
			}
		}
		return null;
	}

	/**
	 * @return Chuyến hiện tại của hướng dẫn viên
	 */
	public Departure getCurrentDeparture() {
		return currentDeparture;
	}

	/**
	 * @return true khi chuyến hiện tại đang chạy
	 */
	public boolean isRunning() {
		return currentDeparture != null
				&& IConstants.DEPARTURE_RUNNING.equals(
						currentDeparture.getStatus());
	}

	/**
	 * @return Mã chuyến được chọn
	 */
	public Integer getSelectedDepartureId() {
		return selectedDepartureId;
	}

	/**
	 * Chọn chuyến cần thao tác.
	 * @param selectedDepartureId Mã chuyến
	 */
	public void setSelectedDepartureId(Integer selectedDepartureId) {
		this.selectedDepartureId = selectedDepartureId;
	}

	/**
	 * @return Mã điểm dừng được chọn
	 */
	public Integer getSelectedStopId() {
		return selectedStopId;
	}

	/**
	 * Chọn điểm dừng cần check-in hoặc điểm danh.
	 * @param selectedStopId Mã điểm dừng
	 */
	public void setSelectedStopId(Integer selectedStopId) {
		this.selectedStopId = selectedStopId;
	}

	/**
	 * @return Loại thông báo đang chọn
	 */
	public String getSelectedNoticeType() {
		return selectedNoticeType;
	}

	/**
	 * Chọn loại thông báo.
	 * @param selectedNoticeType Loại thông báo
	 */
	public void setSelectedNoticeType(String selectedNoticeType) {
		this.selectedNoticeType = selectedNoticeType;
	}

	/**
	 * @return Nội dung thông báo
	 */
	public String getNoticeContent() {
		return noticeContent;
	}

	/**
	 * Nhập nội dung thông báo.
	 * @param noticeContent Nội dung thông báo
	 */
	public void setNoticeContent(String noticeContent) {
		this.noticeContent = noticeContent;
	}

	/**
	 * @return Mã chuyến khách đang xem
	 */
	public Integer getSelectedCustomerDepartureId() {
		return selectedCustomerDepartureId;
	}

	/**
	 * @return Danh sách lựa chọn loại thông báo
	 */
	public List<NoticeOption> getNoticeOptions() {
		return List.of(
				new NoticeOption(IConstants.NOTICE_DELAY, "Trễ lịch trình"),
				new NoticeOption(IConstants.NOTICE_SCHEDULE_CHANGE,
						"Đổi lịch"),
				new NoticeOption(IConstants.NOTICE_WEATHER, "Thời tiết"),
				new NoticeOption(IConstants.NOTICE_EMERGENCY, "Khẩn cấp"));
	}

	/**
	 * Chuyến khởi hành dùng trong danh sách của hướng dẫn viên.
	 */
	public static final class DepartureOption implements Serializable {

		private static final long serialVersionUID = 1L;
		private final Departure departure;
		private final Integer departureId;
		private final String label;

		/**
		 * Tạo lựa chọn chuyến.
		 * @param departure Chuyến
		 * @param tourName Tên tour
		 */
		public DepartureOption(Departure departure, String tourName) {
			this.departure = departure;
			this.departureId = departure.getDepartureId();
			this.label = tourName + " - "
					+ departure.getStartAt().format(DATE_TIME_FORMAT);
		}

		/**
		 * @return Chuyến
		 */
		public Departure getDeparture() {
			return departure;
		}

		/**
		 * @return Mã chuyến
		 */
		public Integer getDepartureId() {
			return departureId;
		}

		/**
		 * @return Nhãn chuyến
		 */
		public String getLabel() {
			return label;
		}
	}

	/**
	 * Điểm dừng cùng tiến độ check-in.
	 */
	public static final class StopRow implements Serializable {

		private static final long serialVersionUID = 1L;
		private final TourStop stop;
		private final String placeName;
		private final StopCheckin checkin;

		/**
		 * Tạo dòng điểm dừng.
		 * @param stop Điểm dừng
		 * @param placeName Tên địa điểm
		 * @param checkin Check-in đã ghi nhận
		 */
		public StopRow(TourStop stop, String placeName,
				StopCheckin checkin) {
			this.stop = stop;
			this.placeName = placeName;
			this.checkin = checkin;
		}

		/**
		 * @return Điểm dừng
		 */
		public TourStop getStop() {
			return stop;
		}

		/**
		 * @return Tên địa điểm
		 */
		public String getPlaceName() {
			return placeName;
		}

		/**
		 * @return Check-in hoặc null
		 */
		public StopCheckin getCheckin() {
			return checkin;
		}
	}

	/**
	 * Hành khách và trạng thái điểm danh.
	 */
	public static final class PassengerRow implements Serializable {

		private static final long serialVersionUID = 1L;
		private final Passenger passenger;
		private boolean present;

		/**
		 * Tạo dòng hành khách.
		 * @param passenger Hành khách
		 * @param present Trạng thái có mặt
		 */
		public PassengerRow(Passenger passenger, boolean present) {
			this.passenger = passenger;
			this.present = present;
		}

		/**
		 * @return Hành khách
		 */
		public Passenger getPassenger() {
			return passenger;
		}

		/**
		 * @return true nếu có mặt
		 */
		public boolean isPresent() {
			return present;
		}

		/**
		 * Cập nhật lựa chọn điểm danh.
		 * @param present true nếu có mặt
		 */
		public void setPresent(boolean present) {
			this.present = present;
		}
	}

	/**
	 * Một chuyến trên dashboard người tạo.
	 */
	public static final class DashboardRow implements Serializable {

		private static final long serialVersionUID = 1L;
		private final Departure departure;
		private final String tourName;
		private final int stopCount;
		private final List<StopCheckin> checkins;
		private final String mapJson;
		private final String latestLocation;
		private final String nextStopName;
		private final long overdueMinutes;

		/**
		 * Tạo dòng dashboard.
		 * @param departure Chuyến
		 * @param tourName Tên tour
		 * @param stopCount Tổng điểm dừng
		 * @param checkins Điểm đã check-in
		 * @param mapJson Dữ liệu bản đồ
		 * @param latestLocation Tọa độ mới nhất, null nếu chưa có
		 * @param nextStopName Điểm dừng kế tiếp, null nếu đã đi hết
		 * @param overdueMinutes Số phút quá giờ dự kiến mà chưa check-in
		 */
		public DashboardRow(Departure departure, String tourName,
				int stopCount, List<StopCheckin> checkins,
				String mapJson, String latestLocation,
				String nextStopName, long overdueMinutes) {
			this.departure = departure;
			this.tourName = tourName;
			this.stopCount = stopCount;
			this.checkins = List.copyOf(checkins);
			this.mapJson = mapJson;
			this.latestLocation = latestLocation;
			this.nextStopName = nextStopName;
			this.overdueMinutes = overdueMinutes;
		}

		/**
		 * @return Chuyến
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
		 * @return Tổng điểm dừng
		 */
		public int getStopCount() {
			return stopCount;
		}

		/**
		 * @return Số điểm đã check-in
		 */
		public int getCheckedCount() {
			return checkins.size();
		}

		/**
		 * @return Số điểm dừng bị trễ trên 10 phút
		 */
		public long getDelayCount() {
			return checkins.stream()
					.filter(checkin -> checkin.getDelayMinutes() != null
					&& checkin.getDelayMinutes() > 10)
					.count();
		}

		/**
		 * @return Độ trễ lớn nhất tính theo phút
		 */
		public int getMaxDelayMinutes() {
			return checkins.stream()
					.map(StopCheckin::getDelayMinutes)
					.filter(Objects::nonNull)
					.max(Integer::compareTo).orElse(0);
		}

		/**
		 * @return Phần trăm tiến độ
		 */
		public int getProgressPercent() {
			return stopCount <= 0 ? 0
					: Math.max(0, Math.min(100,
							checkins.size() * 100 / stopCount));
		}

		/**
		 * @return Vị trí GPS gần nhất
		 */
		/**
		 * @return Các điểm trên bản đồ SVG
		 */
		public String getNextStopName() {
			return nextStopName;
		}

		public long getOverdueMinutes() {
			return overdueMinutes;
		}

		public boolean isOverdue() {
			return overdueMinutes > IConstants.LATE_MINUTES;
		}

		public String getMapJson() {
			return mapJson;
		}

		public String getLatestLocation() {
			return latestLocation;
		}

		/**
		 * @return Chuỗi tọa độ SVG cho đường đi
		 */
	}

	/**
	 * Một chuyến khách đang theo dõi.
	 */
	public static final class CustomerTripRow implements Serializable {

		private static final long serialVersionUID = 1L;
		private final Departure departure;
		private final String tourName;
		private final int stopCount;
		private final List<StopCheckin> checkins;
		private final String mapJson;
		private final String latestLocation;
		private final List<Notification> notices;

		/**
		 * Tạo dòng theo dõi chuyến.
		 * @param departure Chuyến
		 * @param tourName Tên tour
		 * @param stopCount Tổng điểm dừng
		 * @param checkins Điểm đã check-in
		 * @param mapJson Dữ liệu bản đồ
		 * @param latestLocation Tọa độ mới nhất, null nếu chưa có
		 * @param notices Thông báo chuyến
		 */
		public CustomerTripRow(Departure departure, String tourName,
				int stopCount, List<StopCheckin> checkins,
				String mapJson, String latestLocation,
				List<Notification> notices) {
			this.departure = departure;
			this.tourName = tourName;
			this.stopCount = stopCount;
			this.checkins = List.copyOf(checkins);
			this.mapJson = mapJson;
			this.latestLocation = latestLocation;
			this.notices = List.copyOf(notices);
		}

		/**
		 * @return Chuyến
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
		 * @return Số điểm dừng
		 */
		public int getStopCount() {
			return stopCount;
		}

		/**
		 * @return Số điểm đã check-in
		 */
		public int getCheckedCount() {
			return checkins.size();
		}

		/**
		 * @return Phần trăm tiến độ
		 */
		public int getProgressPercent() {
			return stopCount <= 0 ? 0
					: Math.max(0, Math.min(100,
							checkins.size() * 100 / stopCount));
		}

		/**
		 * @return Điểm đã check-in
		 */
		public List<StopCheckin> getCheckins() {
			return checkins;
		}

		/**
		 * @return Đường GPS trong SVG
		 */
		public String getMapJson() {
			return mapJson;
		}

		public String getLatestLocation() {
			return latestLocation;
		}

		/**
		 * @return Chuỗi tọa độ SVG
		 */
		/**
		 * @return Thông báo chuyến mới nhất
		 */
		public List<Notification> getNotices() {
			return notices;
		}
	}

	/**
	 * Lựa chọn loại thông báo.
	 */
	public static final class NoticeOption implements Serializable {

		private static final long serialVersionUID = 1L;
		private final String value;
		private final String label;

		/**
		 * Tạo lựa chọn thông báo.
		 * @param value Mã loại
		 * @param label Nhãn
		 */
		public NoticeOption(String value, String label) {
			this.value = value;
			this.label = label;
		}

		/**
		 * @return Mã loại
		 */
		public String getValue() {
			return value;
		}

		/**
		 * @return Nhãn loại
		 */
		public String getLabel() {
			return label;
		}
	}


	// Getters and Setters ----------------------------------------

}
