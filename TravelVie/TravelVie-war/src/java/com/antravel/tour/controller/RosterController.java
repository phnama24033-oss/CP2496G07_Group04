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
import com.antravel.entity.Notification;
import com.antravel.entity.TripAssignment;
import com.antravel.entity.UserAccount;
import com.antravel.support.service.NoticeService;
import com.antravel.tour.service.GuideWorkload;
import com.antravel.tour.service.RosterService;
import com.antravel.tour.service.ScheduleConflict;
import com.antravel.tour.service.TourStatFilter;
import com.antravel.tour.service.TourStatService;
import com.antravel.tour.service.TripStat;
import jakarta.ejb.EJB;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.text.MessageFormat;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.stream.IntStream;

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
	private TourStatService tourStatService;

	@EJB
	private AccountService accountService;

	@EJB
	private NoticeService noticeService;

	private List<TripStat> departureOptions = new ArrayList<TripStat>();
	private List<UserAccount> guideOptions = new ArrayList<UserAccount>();
	private List<UserAccount> staffOptions = new ArrayList<UserAccount>();
	private List<AssignmentRow> assignmentRows =
			new ArrayList<AssignmentRow>();
	private List<TripStat> scheduleRows = new ArrayList<TripStat>();
	private List<Notification> reminders = new ArrayList<Notification>();
	private List<GuideWorkload> workloads = new ArrayList<GuideWorkload>();
	private YearMonth workloadMonth = YearMonth.now(BUSINESS_ZONE);
	private Integer selectedDepartureId;
	private Integer selectedUserId;
	private String selectedDuty = IConstants.DUTY_GUIDE;
	private List<ScheduleConflict> conflicts =
			new ArrayList<ScheduleConflict>();
	private String scheduleMonth;
	private String scheduleStatus;
	private boolean managerInitialized;
	private boolean scheduleInitialized;

	private static final DateTimeFormatter DATE_TIME_FORMAT =
			DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
	private static final DateTimeFormatter MONTH_FORMAT =
			DateTimeFormatter.ofPattern("MM/yyyy");
	private static final ZoneId BUSINESS_ZONE =
			ZoneId.of("Asia/Ho_Chi_Minh");
	private static final int CHART_MONTHS = 6;
	private static final int MAX_REMINDERS = 10;
	private static final int LANE_HEIGHT = 34;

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
				selectedDepartureId = departureOptions.get(0)
						.getDeparture().getDepartureId();
				loadAssignments();
			}
			showSelectedMonth();
			loadWorkloads();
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
		runAction(() -> {
			loadSchedule();
			loadReminders();
		}, null);
	}

	/**
	 * Tải lại nhắc nhở khi chuyến có sự kiện mới.
	 */
	public void refreshReminders() {
		runAction(this::loadReminders, null);
	}

	/**
	 * Đánh dấu một nhắc nhở đã đọc.
	 * @param reminder Nhắc nhở
	 */
	public void actionReadReminder(Notification reminder) {
		runAction(() -> noticeService.markRead(getCurrentUserId(),
				reminder.getNotificationId()), null);
		refreshReminders();
	}

	/**
	 * Tải lại danh sách nhân sự khi thay đổi nhiệm vụ.
	 */
	public void onDutyChange() {
		selectedUserId = null;
		loadConflicts();
	}

	/**
	 * Kiểm tra trùng lịch ngay khi chọn nhân sự, trước khi bấm phân công.
	 */
	public void onStaffChange() {
		loadConflicts();
	}

	/**
	 * Tải danh sách phân công theo chuyến đang chọn.
	 */
	public void onDepartureChange() {
		selectedUserId = null;
		loadConflicts();
		showSelectedMonth();
		runAction(() -> {
			loadAssignments();
			loadWorkloads();
		}, null);
	}

	/**
	 * Chuyển lịch của các hướng dẫn viên sang tháng khác.
	 * @param step Số tháng, âm nếu lùi lại
	 */
	public void actionShiftMonth(int step) {
		workloadMonth = workloadMonth.plusMonths(step);
		runAction(this::loadWorkloads, null);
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
			runAction(() -> {
				loadAssignments();
				loadWorkloads();
			}, null);
		}
		loadConflicts();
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
			runAction(() -> {
				loadAssignments();
				loadWorkloads();
			}, null);
		}
	}

	// Methods ---------------------------------------------------

	private boolean isViewOnly() {
		return IConstants.ROLE_ADMIN.equals(getCurrentRole());
	}

	/**
	 * Tải các chuyến trùng lịch của nhân sự đang chọn.
	 */
	private void loadConflicts() {
		conflicts = new ArrayList<ScheduleConflict>();
		if (selectedDepartureId != null && selectedUserId != null) {
			runAction(() -> conflicts = rosterService.findScheduleConflicts(
					selectedDepartureId, selectedUserId, getCurrentUserId()),
					null);
		}
	}

	/**
	 * Mô tả một chuyến trùng lịch.
	 * @param conflict Chuyến trùng
	 * @return Tên chuyến và khoảng thời gian trùng
	 */
	public String conflictLabel(ScheduleConflict conflict) {
		FacesContext context = FacesContext.getCurrentInstance();
		return MessageFormat.format(context.getApplication()
				.getResourceBundle(context, "msg")
				.getString("roster.conflict.item"), conflict.getTourName(),
				conflict.getFromTime().format(DATE_TIME_FORMAT),
				conflict.getToTime().format(DATE_TIME_FORMAT));
	}

	/**
	 * Tải các chuyến đang lên lịch thuộc tour của người tạo hiện tại.
	 */
	private void loadDepartureOptions() {
		// Chuyến đã mở vẫn phải chạy dù tour đã tạm dừng hoặc xóa mềm
		departureOptions = tourStatService.findTrips(getCurrentUserId(),
				TourStatFilter.ofStatus(IConstants.DEPARTURE_SCHEDULED));
	}

	private void loadWorkloads() {
		workloads = tourStatService.findGuideWorkload(getCurrentUserId(),
				workloadMonth);
	}

	/**
	 * Mở lịch hướng dẫn viên ở tháng của chuyến đang chọn.
	 */
	private void showSelectedMonth() {
		for (TripStat option : departureOptions) {
			if (option.getDeparture().getDepartureId().equals(
					selectedDepartureId)) {
				workloadMonth = YearMonth.from(
						option.getDeparture().getStartAt());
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

	private void loadReminders() {
		reminders = new ArrayList<Notification>(
				noticeService.findOpenReminders(getCurrentUserId(),
						IConstants.NOTICE_CHAT, MAX_REMINDERS));
		reminders.addAll(noticeService.findOpenReminders(getCurrentUserId(),
				IConstants.NOTICE_DELAY, MAX_REMINDERS));
	}

	/**
	 * @return Tin nhắn và nhắc nhở check-in chưa đọc của các chuyến đang chạy
	 */
	public List<Notification> getReminders() {
		return reminders;
	}

	/**
	 * Tải lịch phân công của chính người dùng đang đăng nhập.
	 */
	private void loadSchedule() {
		scheduleRows = tourStatService.findAssignedTrips(getCurrentUserId());
	}

	/**
	 * Chuyến kéo qua hai tháng được tính cho cả hai tháng.
	 * @param departure Chuyến
	 * @param month Tháng dạng yyyy-MM
	 * @return true nếu chuyến diễn ra trong tháng
	 */
	private boolean isInMonth(Departure departure, String month) {
		return tripMonths(departure).contains(month);
	}

	private List<String> tripMonths(Departure departure) {
		List<String> months = new ArrayList<String>();
		if (departure.getStartAt() == null) {
			return months;
		}
		YearMonth last = YearMonth.from(departure.getEndAt() == null
				? departure.getStartAt() : departure.getEndAt());
		for (YearMonth month = YearMonth.from(departure.getStartAt());
				!month.isAfter(last); month = month.plusMonths(1)) {
			months.add(month.toString());
		}
		return months;
	}

	private long countSchedule(Predicate<Departure> condition) {
		return scheduleRows.stream().map(TripStat::getDeparture)
				.filter(condition).count();
	}

	/**
	 * Thẻ số liệu theo tháng đang lọc, không chọn tháng thì tính tất cả.
	 * @param departure Chuyến
	 * @return true nếu chuyến thuộc tháng đang lọc
	 */
	private boolean isInFilterMonth(Departure departure) {
		return scheduleMonth == null || scheduleMonth.isEmpty()
				|| isInMonth(departure, scheduleMonth);
	}

	private YearMonth workMonth() {
		return scheduleMonth == null || scheduleMonth.isEmpty()
				? YearMonth.now(BUSINESS_ZONE)
				: YearMonth.parse(scheduleMonth);
	}

	/**
	 * Vị trí của một chuyến trên dải lịch tháng, phần ngoài tháng bị cắt.
	 * @param trip Chuyến
	 * @return Thuộc tính style
	 */
	public String tripStyle(GuideWorkload.GuideTrip trip) {
		LocalDateTime start = workloadMonth.atDay(1).atStartOfDay();
		LocalDateTime end = workloadMonth.plusMonths(1).atDay(1)
				.atStartOfDay();
		LocalDateTime from = trip.getDeparture().getStartAt();
		LocalDateTime to = trip.getDeparture().getEndAt();
		double total = Duration.between(start, end).toMinutes();
		double left = from.isAfter(start)
				? Duration.between(start, from).toMinutes() / total : 0;
		double right = to.isBefore(end)
				? Duration.between(start, to).toMinutes() / total : 1;
		return String.format(Locale.ROOT,
				"left: %.3f%%; width: %.3f%%; top: %dpx;", left * 100,
				(right - left) * 100, trip.getLane() * LANE_HEIGHT);
	}

	/**
	 * Chiều cao hàng đủ chỗ cho các khối trùng giờ.
	 * @param workload Lịch của một hướng dẫn viên
	 * @return Thuộc tính style
	 */
	public String rowStyle(GuideWorkload workload) {
		return "height: " + workload.getLaneCount() * LANE_HEIGHT + "px;";
	}

	/**
	 * @param month Tháng dạng yyyy-MM
	 * @return Nhãn tháng dạng MM/yyyy
	 */
	public String monthLabel(String month) {
		return YearMonth.parse(month).format(MONTH_FORMAT);
	}

	/**
	 * @param departure Chuyến trong lịch
	 * @return true nếu còn mở được trang thực hiện tour
	 */
	public boolean canOpenTrip(Departure departure) {
		return IConstants.DEPARTURE_SCHEDULED.equals(departure.getStatus())
				|| IConstants.DEPARTURE_RUNNING.equals(departure.getStatus());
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
	public List<TripStat> getDepartureOptions() {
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
	 * @return Lịch chuyến cá nhân theo tháng và trạng thái đang lọc
	 */
	public List<TripStat> getScheduleRows() {
		return scheduleRows.stream()
				.filter(row -> scheduleMonth == null
						|| scheduleMonth.isEmpty()
						|| isInMonth(row.getDeparture(), scheduleMonth))
				.filter(row -> scheduleStatus == null
						|| scheduleStatus.isEmpty()
						|| scheduleStatus.equals(
								row.getDeparture().getStatus()))
				.toList();
	}

	/**
	 * @return Các tháng có chuyến, mới nhất trước
	 */
	public List<String> getScheduleMonths() {
		TreeSet<String> months = new TreeSet<String>();
		for (TripStat row : scheduleRows) {
			months.addAll(tripMonths(row.getDeparture()));
		}
		return new ArrayList<String>(months.descendingSet());
	}

	public List<String> getScheduleStatuses() {
		return TourText.DEPARTURE_STATUSES;
	}

	/**
	 * @return Số chuyến đang lên lịch chưa tới giờ khởi hành
	 */
	public long getUpcomingCount() {
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		return countSchedule(departure -> isInFilterMonth(departure)
				&& IConstants.DEPARTURE_SCHEDULED.equals(
						departure.getStatus())
				&& departure.getStartAt().isAfter(now));
	}

	/**
	 * @return Số chuyến đang lên lịch nhưng đã quá giờ khởi hành
	 */
	public long getMissedStartCount() {
		LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
		return countSchedule(departure -> isInFilterMonth(departure)
				&& IConstants.DEPARTURE_SCHEDULED.equals(
						departure.getStatus())
				&& !departure.getStartAt().isAfter(now));
	}

	public long getFinishedCount() {
		return countSchedule(departure -> isInFilterMonth(departure)
				&& IConstants.DEPARTURE_FINISHED.equals(
						departure.getStatus()));
	}

	public String getWorkMonthLabel() {
		return workMonth().format(MONTH_FORMAT);
	}

	/**
	 * @return Số ngày có chuyến trong tháng, không tính chuyến đã hủy và
	 * không đếm trùng ngày có nhiều chuyến
	 */
	public int getWorkDayCount() {
		YearMonth month = workMonth();
		TreeSet<LocalDate> days = new TreeSet<LocalDate>();
		for (TripStat row : scheduleRows) {
			Departure departure = row.getDeparture();
			if (IConstants.DEPARTURE_CANCELLED.equals(departure.getStatus())
					|| !isInMonth(departure, month.toString())) {
				continue;
			}
			LocalDate last = departure.getEndAt().toLocalDate();
			for (LocalDate day = departure.getStartAt().toLocalDate();
					!day.isAfter(last); day = day.plusDays(1)) {
				if (YearMonth.from(day).equals(month)) {
					days.add(day);
				}
			}
		}
		return days.size();
	}

	/**
	 * @return Biểu đồ số chuyến 6 tháng gần nhất, không tính chuyến đã hủy
	 */
	public TourChartJson getScheduleChart() {
		TourChartJson chart = TourChartJson.columns(
				TourText.get("schedule.month"));
		List<Long> counts = new ArrayList<Long>();
		for (int i = CHART_MONTHS - 1; i >= 0; i--) {
			YearMonth month = YearMonth.now(BUSINESS_ZONE).minusMonths(i);
			chart.label(month.format(MONTH_FORMAT),
					month.format(MONTH_FORMAT));
			counts.add(countSchedule(departure ->
					!IConstants.DEPARTURE_CANCELLED.equals(
							departure.getStatus())
					&& isInMonth(departure, month.toString())));
		}
		return chart.series(TourText.get("stat.tripCount"), counts,
				TourChartJson.COLOR_MAIN)
				.measure(TourText.get("stat.unit.trip"));
	}

	public String getScheduleMonth() {
		return scheduleMonth;
	}

	public void setScheduleMonth(String scheduleMonth) {
		this.scheduleMonth = scheduleMonth;
	}

	public String getScheduleStatus() {
		return scheduleStatus;
	}

	public void setScheduleStatus(String scheduleStatus) {
		this.scheduleStatus = scheduleStatus;
	}

	/**
	 * @return Các chuyến trùng lịch của nhân sự đang chọn
	 */
	public List<ScheduleConflict> getConflicts() {
		return conflicts;
	}

	/**
	 * @return true khi hướng dẫn viên đang chọn bị trùng lịch
	 */
	public boolean isAssignBlocked() {
		return !conflicts.isEmpty()
				&& IConstants.DUTY_GUIDE.equals(selectedDuty);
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
	 * @return Lịch từng hướng dẫn viên trong tháng đang xem
	 */
	public List<GuideWorkload> getWorkloads() {
		return workloads;
	}

	public String getWorkloadMonthLabel() {
		return workloadMonth.format(MONTH_FORMAT);
	}

	/**
	 * @return Các ngày trong tháng đang xem
	 */
	public List<Integer> getWorkloadDays() {
		return IntStream.rangeClosed(1, workloadMonth.lengthOfMonth())
				.boxed().toList();
	}

	/**
	 * @return true nếu có hướng dẫn viên bị trùng lịch trong tháng
	 */
	public boolean isWorkloadConflicted() {
		return workloads.stream().flatMap(item -> item.getTrips().stream())
				.anyMatch(GuideWorkload.GuideTrip::isConflicted);
	}

	/**
	 * @return Biểu đồ số chuyến của từng hướng dẫn viên trong tháng
	 */
	public TourChartJson getWorkloadChart() {
		TourChartJson chart = TourChartJson.bars(
				TourText.get("common.tourGuide"));
		List<Integer> counts = new ArrayList<Integer>();
		for (GuideWorkload workload : workloads) {
			chart.label(TourText.shorten(workload.getFullName()),
					workload.getFullName());
			counts.add(workload.getTripCount());
		}
		return chart.series(TourText.get("stat.tripCount"), counts,
				TourChartJson.COLOR_MAIN)
				.measure(TourText.get("stat.unit.trip"));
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
}
