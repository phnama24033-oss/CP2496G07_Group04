//--------------------------- MAIN ---------------------------//
//  Filename	:	RosterController.java
//  Purpose		:	Backing bean cua phân công hướng dẫn viên và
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

import com.antravel.account.service.AccountService;
import com.antravel.common.BaseController;
import com.antravel.common.IConstants;
import com.antravel.entity.Departure;
import com.antravel.entity.Tour;
import com.antravel.entity.TripAssignment;
import com.antravel.entity.UserAccount;
import com.antravel.tour.service.DepartureService;
import com.antravel.tour.service.RosterService;
import com.antravel.tour.service.TourService;
import jakarta.ejb.EJB;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Backing bean: Phân công hướng dẫn viên và nhân viên.
 * @author Project Team
 */
@Named
@ViewScoped
public class RosterController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private RosterService rosterService;

	@EJB
	private DepartureService departureService;

	@EJB
	private TourService tourService;

	@EJB
	private AccountService accountService;

	private List<DepartureOption> departureOptions =
			new ArrayList<DepartureOption>();
	private List<UserAccount> guideOptions = new ArrayList<UserAccount>();
	private List<UserAccount> staffOptions = new ArrayList<UserAccount>();
	private List<AssignmentRow> assignmentRows =
			new ArrayList<AssignmentRow>();
	private List<ScheduleRow> scheduleRows = new ArrayList<ScheduleRow>();
	private Integer selectedDepartureId;
	private Integer selectedUserId;
	private String selectedDuty = IConstants.DUTY_GUIDE;
	private boolean managerInitialized;
	private boolean scheduleInitialized;

	private static final DateTimeFormatter DATE_TIME_FORMAT =
			DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

	// Constructors -------------------------------------------------

	public RosterController() {
	}


	// Listeners -------------------------------------------------

	/**
	 * Tải chuyến và nhân sự để người tạo tour quản lý phân công.
	 */
	public void initializeManager() {
		if (managerInitialized) {
			return;
		}
		managerInitialized = true;
		runAction(() -> {
			loadDepartureOptions();
			loadStaffOptions();
			if (!departureOptions.isEmpty()) {
				selectedDepartureId =
						departureOptions.get(0).getDepartureId();
				loadAssignments();
			}
		}, null);
	}

	/**
	 * Tải lịch chuyến được giao cho hướng dẫn viên hiện tại.
	 */
	public void initializeSchedule() {
		if (scheduleInitialized) {
			return;
		}
		scheduleInitialized = true;
		runAction(this::loadSchedule, null);
	}

	/**
	 * Tải lại danh sách nhân sự khi thay đổi nhiệm vụ.
	 */
	public void onDutyChange() {
		selectedUserId = null;
	}

	/**
	 * Tải danh sách phân công theo chuyến đang chọn.
	 */
	public void onDepartureChange() {
		selectedUserId = null;
		runAction(this::loadAssignments, null);
	}

	/**
	 * Lưu phân công, đồng thời hiển thị cảnh báo nếu lịch bị trùng.
	 */
	public void actionAssign() {
		if (selectedDepartureId == null || selectedUserId == null) {
			addError("Vui lòng chọn chuyến và nhân sự cần phân công.");
			return;
		}
		List<String> warnings = new ArrayList<String>();
		if (runAction(() -> warnings.addAll(rosterService.assignStaff(
				selectedDepartureId, selectedUserId, selectedDuty,
				getCurrentUserId())), null)) {
			addInfo("Đã phân công nhân sự cho chuyến.");
			for (String warning : warnings) {
				FacesContext.getCurrentInstance().addMessage(null,
						new FacesMessage(FacesMessage.SEVERITY_WARN,
								warning, null));
			}
			selectedUserId = null;
			runAction(this::loadAssignments, null);
		}
	}

	/**
	 * Bỏ phân công nhân sự khỏi chuyến đang lên lịch.
	 * @param row Dòng phân công cần xóa
	 */
	public void actionRemove(AssignmentRow row) {
		if (row == null || row.getAssignment() == null) {
			addError("Không tìm thấy phân công cần xóa.");
			return;
		}
		if (runAction(() -> rosterService.removeStaff(
				row.getAssignment().getDepartureId(),
				row.getAssignment().getUserId(), getCurrentUserId()),
				"Đã bỏ phân công nhân sự.")) {
			runAction(this::loadAssignments, null);
		}
	}

	// Methods ---------------------------------------------------

	private boolean isViewOnly() {
		return IConstants.ROLE_ADMIN.equals(getCurrentRole());
	}

	/**
	 * Tải các chuyến đang lên lịch thuộc tour của người tạo hiện tại.
	 */
	private void loadDepartureOptions() {
		departureOptions = new ArrayList<DepartureOption>();
		// Chuyến đã mở vẫn phải chạy dù tour đã tạm dừng hoặc xóa mềm
		for (Tour tour : isViewOnly()
				? tourService.findAllToursForAdmin(getCurrentUserId())
				: tourService.findToursForOperation(getCurrentUserId())) {
			for (Departure departure
					: departureService.findDepartures(tour.getTourId())) {
				if (IConstants.DEPARTURE_SCHEDULED.equals(
						departure.getStatus())) {
					departureOptions.add(new DepartureOption(departure,
							tour.getTourName()));
				}
			}
		}
	}

	/**
	 * Tải hướng dẫn viên và nhân viên đang hoạt động.
	 */
	private void loadStaffOptions() {
		guideOptions = activeUsers(
				accountService.findUsers(IConstants.ROLE_GUIDE));
		staffOptions = new ArrayList<UserAccount>();
		staffOptions.addAll(activeUsers(
				accountService.findUsers(IConstants.ROLE_OPERATOR)));
		staffOptions.addAll(activeUsers(
				accountService.findUsers(IConstants.ROLE_TOUR_CREATOR)));
	}

	/**
	 * Chỉ giữ tài khoản nhân sự đang hoạt động.
	 * @param users Danh sách tài khoản
	 * @return Tài khoản đang hoạt động
	 */
	private List<UserAccount> activeUsers(List<UserAccount> users) {
		List<UserAccount> active = new ArrayList<UserAccount>();
		for (UserAccount user : users) {
			if (IConstants.USER_ACTIVE.equals(user.getStatus())) {
				active.add(user);
			}
		}
		return active;
	}

	/**
	 * Tải danh sách phân công và tên nhân sự cho chuyến đã chọn.
	 */
	private void loadAssignments() {
		assignmentRows = new ArrayList<AssignmentRow>();
		if (selectedDepartureId == null) {
			return;
		}
		for (TripAssignment assignment : isViewOnly()
				? rosterService.findAssignments(selectedDepartureId)
				: rosterService.findAssignments(selectedDepartureId,
						getCurrentUserId())) {
			UserAccount user = accountService.findUser(assignment.getUserId());
			assignmentRows.add(new AssignmentRow(assignment,
					user == null ? "Tài khoản #" + assignment.getUserId()
							: user.getFullName()));
		}
	}

	/**
	 * Tải lịch phân công của chính người dùng đang đăng nhập.
	 */
	private void loadSchedule() {
		scheduleRows = new ArrayList<ScheduleRow>();
		Integer userId = getCurrentUserId();
		for (Departure departure : rosterService.findSchedule(userId, userId)) {
			Tour tour = tourService.findTour(departure.getTourId());
			scheduleRows.add(new ScheduleRow(departure,
					tour == null ? "Tour #" + departure.getTourId()
							: tour.getTourName()));
		}
	}

	/**
	 * Tạo nhãn thời gian chuyến.
	 * @param departure Chuyến cần hiển thị
	 * @return Thời gian bắt đầu và kết thúc
	 */
	public String departureTimeLabel(Departure departure) {
		if (departure == null || departure.getStartAt() == null) {
			return "";
		}
		String label = departure.getStartAt().format(DATE_TIME_FORMAT);
		if (departure.getEndAt() != null) {
			label += " - " + departure.getEndAt().format(DATE_TIME_FORMAT);
		}
		return label;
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
	 * Hiển thị nhãn tiếng Việt cho nhiệm vụ phân công.
	 * @param duty Mã nhiệm vụ
	 * @return Nhãn nhiệm vụ
	 */
	public String dutyLabel(String duty) {
		return IConstants.DUTY_GUIDE.equals(duty)
				? "Hướng dẫn viên" : "Nhân viên hỗ trợ";
	}

	// Getters and Setters ----------------------------------------

	/**
	 * @return Các chuyến có thể phân công
	 */
	public List<DepartureOption> getDepartureOptions() {
		return departureOptions;
	}

	/**
	 * @return Hướng dẫn viên đang hoạt động
	 */
	public List<UserAccount> getGuideOptions() {
		return guideOptions;
	}

	/**
	 * @return Nhân viên hỗ trợ đang hoạt động
	 */
	public List<UserAccount> getStaffOptions() {
		return staffOptions;
	}

	/**
	 * @return Nhân sự được phép chọn theo nhiệm vụ
	 */
	public List<UserAccount> getAssignableUsers() {
		List<UserAccount> result = new ArrayList<UserAccount>();
		for (UserAccount user : IConstants.DUTY_GUIDE.equals(selectedDuty)
				? guideOptions : staffOptions) {
			// Người đã có trong chuyến thì không cho chọn lại
			if (assignmentRows.stream().noneMatch(row -> user.getUserId()
					.equals(row.getAssignment().getUserId()))) {
				result.add(user);
			}
		}
		return result;
	}

	/**
	 * @return Các nhân sự đã phân công
	 */
	public List<AssignmentRow> getAssignmentRows() {
		return assignmentRows;
	}

	/**
	 * @return Lịch chuyến cá nhân
	 */
	public List<ScheduleRow> getScheduleRows() {
		return scheduleRows;
	}

	/**
	 * @return Mã chuyến được chọn
	 */
	public Integer getSelectedDepartureId() {
		return selectedDepartureId;
	}

	/**
	 * Chọn chuyến cần quản lý.
	 * @param selectedDepartureId Mã chuyến
	 */
	public void setSelectedDepartureId(Integer selectedDepartureId) {
		this.selectedDepartureId = selectedDepartureId;
	}

	/**
	 * @return Mã nhân sự được chọn
	 */
	public Integer getSelectedUserId() {
		return selectedUserId;
	}

	/**
	 * Chọn nhân sự cần phân công.
	 * @param selectedUserId Mã nhân sự
	 */
	public void setSelectedUserId(Integer selectedUserId) {
		this.selectedUserId = selectedUserId;
	}

	/**
	 * @return Nhiệm vụ được chọn
	 */
	public String getSelectedDuty() {
		return selectedDuty;
	}

	/**
	 * Chọn nhiệm vụ phân công.
	 * @param selectedDuty Nhiệm vụ
	 */
	public void setSelectedDuty(String selectedDuty) {
		this.selectedDuty = selectedDuty;
	}

	/**
	 * Thông tin chuyến dùng trong danh sách chọn.
	 */
	public static final class DepartureOption implements Serializable {

		private static final long serialVersionUID = 1L;
		private final Integer departureId;
		private final Departure departure;
		private final String tourName;

		/**
		 * Tạo lựa chọn chuyến.
		 * @param departure Chuyến
		 * @param tourName Tên tour
		 */
		public DepartureOption(Departure departure, String tourName) {
			this.departure = departure;
			this.departureId = departure.getDepartureId();
			this.tourName = tourName;
		}

		/**
		 * @return Mã chuyến
		 */
		public Integer getDepartureId() {
			return departureId;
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
	}

	/**
	 * Dòng hiển thị một nhân sự đã phân công.
	 */
	public static final class AssignmentRow implements Serializable {

		private static final long serialVersionUID = 1L;
		private final TripAssignment assignment;
		private final String fullName;

		/**
		 * Tạo dòng phân công.
		 * @param assignment Thông tin phân công
		 * @param fullName Tên nhân sự
		 */
		public AssignmentRow(TripAssignment assignment, String fullName) {
			this.assignment = assignment;
			this.fullName = fullName;
		}

		/**
		 * @return Phân công
		 */
		public TripAssignment getAssignment() {
			return assignment;
		}

		/**
		 * @return Tên nhân sự
		 */
		public String getFullName() {
			return fullName;
		}
	}

	/**
	 * Dòng hiển thị chuyến trong lịch cá nhân.
	 */
	public static final class ScheduleRow implements Serializable {

		private static final long serialVersionUID = 1L;
		private final Departure departure;
		private final String tourName;

		/**
		 * Tạo dòng lịch chuyến.
		 * @param departure Chuyến
		 * @param tourName Tên tour
		 */
		public ScheduleRow(Departure departure, String tourName) {
			this.departure = departure;
			this.tourName = tourName;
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
	}
}
