//--------------------------- MAIN ---------------------------//
//  Filename	:	EventTaskController.java
//  Purpose		:	Backing bean cua timeline công việc và phân công
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	20/12/2026
//  Content		:	Timeline dạng thanh ngang (Gantt), khung chi tiết việc,
//				biểu đồ tải nhân sự; người được giao tự cập nhật tiến độ
//  ChangedSign	:	@event
package com.antravel.event.controller;

import com.antravel.account.service.AccountService;
import com.antravel.account.controller.AvatarStorage;
import com.antravel.common.BaseController;
import com.antravel.common.IConstants;
import com.antravel.entity.EventPlan;
import com.antravel.entity.EventTask;
import com.antravel.entity.UserAccount;
import com.antravel.event.service.EventTaskService;
import jakarta.ejb.EJB;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Backing bean: Timeline công việc, phân công và tiến độ. Danh sách chỉ
 * nạp khi trang cần dùng (gọi invalidate() để nạp lại ở lần hiển thị kế
 * tiếp).
 * @author Nhóm event
 */
@Named
@ViewScoped
public class EventTaskController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final String[] ASSIGNEE_ROLES = {
		IConstants.ROLE_OPERATOR, IConstants.ROLE_GUIDE,
		IConstants.ROLE_ACCOUNTANT};
	private static final int MAX_TICK = 8;
	private static final String NONE_NAME = "Chưa phân công";
	private static final DateTimeFormatter TIME_FORMAT =
			DateTimeFormatter.ofPattern("dd/MM HH:mm", Locale.ROOT);
	private static final DateTimeFormatter HOUR_FORMAT =
			DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT);
	private static final DateTimeFormatter DAY_FORMAT =
			DateTimeFormatter.ofPattern("dd/MM", Locale.ROOT);

	// Private variables ---------------------------------------------

	@EJB
	private EventTaskService eventTaskService;

	@EJB
	private AccountService accountService;

	@Inject
	private EventController eventController;

	private List<EventTask> taskList = new ArrayList<EventTask>();
	private List<UserAccount> assigneeList = new ArrayList<UserAccount>();
	private List<GanttBar> barList = new ArrayList<GanttBar>();
	private List<GanttTick> tickList = new ArrayList<GanttTick>();
	private Map<Integer, String> assigneeNameMap =
			new HashMap<Integer, String>();
	private Map<Integer, String> assigneeAvatarMap =
			new HashMap<Integer, String>();
	private EventTask updateTask = new EventTask();
	private Integer selectedTaskId;
	private Integer selectedAssigneeId;
	private String bandLeft = "0%";
	private String bandWidth = "0%";
	private String nowLeft;
	private boolean mineOnly;
	private boolean mineInit;
	private boolean showEdit;
	private boolean loaded;


	// Constructors -------------------------------------------------

	public EventTaskController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------

	/**
	 * Khi người dùng nhấn nút Thêm công việc
	 * @author Nhóm event
	 */
	public void preAddTask() {
		// Việc mới nối tiếp việc cuối cùng, dài một giờ, đỡ phải chọn giờ lại
		LocalDateTime from = eventController.getEvent().getStartAt();

		for (EventTask task : getTaskList()) {
			from = task.getEndAt().isAfter(from) ? task.getEndAt() : from;
		}
		updateTask = new EventTask();
		updateTask.setEventId(eventController.getEventId());
		updateTask.setStartAt(from);
		updateTask.setEndAt(from.plusHours(1));
		showEdit = true;
	}

	/**
	 * Khi người dùng nhấn nút Sửa công việc
	 * @author Nhóm event
	 * @param task Dòng được chọn
	 */
	public void preEditTask(EventTask task) {
		// Sửa trên bản sao để bấm Hủy thì dòng trong danh sách không đổi
		EventTask copy = new EventTask();

		copy.setTaskId(task.getTaskId());
		copy.setEventId(task.getEventId());
		copy.setAssigneeId(task.getAssigneeId());
		copy.setTitle(task.getTitle());
		copy.setStartAt(task.getStartAt());
		copy.setEndAt(task.getEndAt());
		copy.setStatus(task.getStatus());
		updateTask = copy;
		showEdit = true;
	}

	/**
	 * Khi người dùng nhấn nút Lưu công việc
	 * @author Nhóm event
	 */
	public void actionSaveTask() {
		boolean saved = runAction(() -> eventTaskService.addTask(updateTask,
				getCurrentUserId()),
				"Đã lưu công việc vào timeline.");

		if (saved) {
			showEdit = false;
		}
		afterChange();
	}

	/**
	 * Khi người dùng nhấn nút Hủy ở biểu mẫu
	 * @author Nhóm event
	 */
	public void actionCancelEdit() {
		showEdit = false;
	}

	/**
	 * Khi người dùng nhấn vào một thanh công việc: mở khung chi tiết
	 * @author Nhóm event
	 * @param task Công việc được chọn
	 */
	public void actionSelect(EventTask task) {
		selectedTaskId = task.getTaskId();
		selectedAssigneeId = task.getAssigneeId();
	}

	/**
	 * Khi người dùng đóng khung chi tiết
	 * @author Nhóm event
	 */
	public void actionDeselect() {
		selectedTaskId = null;
		selectedAssigneeId = null;
	}

	/**
	 * Khi người dùng nhấn nút Xóa công việc
	 * @author Nhóm event
	 * @param task Dòng được chọn
	 */
	public void actionDeleteTask(EventTask task) {
		boolean deleted = runAction(() -> eventTaskService.deleteTask(
				task.getTaskId(), getCurrentUserId()), "Đã xóa công việc.");

		if (deleted) {
			actionDeselect();
		}
		afterChange();
	}

	/**
	 * Khi người dùng đổi người phụ trách ở khung chi tiết
	 * @author Nhóm event
	 */
	public void actionAssignSelected() {
		runAction(() -> eventTaskService.assignTask(selectedTaskId,
				selectedAssigneeId, getCurrentUserId()), "Đã phân công.");
		afterChange();
	}

	/**
	 * Khi người dùng đổi trạng thái công việc ở khung chi tiết
	 * @author Nhóm event
	 * @param task Dòng được chọn
	 * @param status Trạng thái mới: TODO, DOING hoặc DONE
	 */
	public void actionProgress(EventTask task, String status) {
		runAction(() -> eventTaskService.updateProgress(task.getTaskId(),
				status, getCurrentUserId()), null);
		afterChange();
	}

	/**
	 * Khi người dùng bật hoặc tắt "chỉ việc của tôi"
	 * @author Nhóm event
	 */
	public void actionToggleMine() {
		invalidate();
	}


	// Methods ---------------------------------------------------

	/**
	 * Đánh dấu cần nạp lại danh sách ở lần hiển thị kế tiếp.
	 * @author Nhóm event
	 */
	public void invalidate() {
		loaded = false;
	}

	/**
	 * Tên tiếng Việt của trạng thái công việc
	 * @author Nhóm event
	 * @param status Trạng thái EventTask.status
	 * @return Tên hiển thị
	 */
	public String taskStatusLabel(String status) {
		if (IConstants.TASK_DOING.equals(status)) {
			return "Đang làm";
		}
		if (IConstants.TASK_DONE.equals(status)) {
			return "Xong";
		}
		return "Chưa làm";
	}

	/**
	 * Tên người phụ trách theo mã
	 * @author Nhóm event
	 * @param userId Mã người dùng
	 * @return Tên, rỗng nếu chưa phân công
	 */
	public String assigneeName(Integer userId) {
		String name = null;

		getTaskList();
		name = userId == null ? null : assigneeNameMap.get(userId);
		return name == null ? "" : name;
	}

	/**
	 * Người dùng được đổi tiến độ của việc này: điều hành phụ trách hoặc
	 * chính người được giao, khi sự kiện đang chuẩn bị hoặc tổ chức.
	 * @author Nhóm event
	 * @param task Công việc cần kiểm tra
	 * @return true nếu được đổi tiến độ
	 */
	public boolean canProgress(EventTask task) {
		boolean running = eventController.isPreparing()
				|| eventController.isRunning();

		return task != null && running && (eventController.isOwner()
				|| (getCurrentUserId() != null
				&& getCurrentUserId().equals(task.getAssigneeId())));
	}

	private void afterChange() {
		invalidate();
		eventController.refresh();
	}

	private void ensureLoaded() {
		if (loaded) {
			return;
		}
		loaded = true;
		if (!mineInit) {
			mineInit = true;
			mineOnly = IConstants.ROLE_GUIDE.equals(getCurrentRole());
		}
		if (eventController.getEventId() == null
				|| eventController.getEvent() == null) {
			taskList = new ArrayList<EventTask>();
			barList = new ArrayList<GanttBar>();
			tickList = new ArrayList<GanttTick>();
			return;
		}
		taskList = eventTaskService.findTasks(eventController.getEventId());
		assigneeList = new ArrayList<UserAccount>();
		String contextPath = FacesContext.getCurrentInstance()
				.getExternalContext().getRequestContextPath();
		for (String role : ASSIGNEE_ROLES) {
			for (UserAccount user : accountService.findUsers(role)) {
				assigneeNameMap.put(user.getUserId(), user.getFullName());
				assigneeAvatarMap.put(user.getUserId(),
						AvatarStorage.imageUrl(user.getAvatarUrl(), contextPath));
				if (IConstants.USER_ACTIVE.equals(user.getStatus())) {
					assigneeList.add(user);
				}
			}
		}
		buildGantt();
	}

	/** Tính vị trí, độ dài từng thanh và các vạch chia thời gian */
	private void buildGantt() {
		EventPlan plan = eventController.getEvent();
		LocalDateTime from = plan.getStartAt();
		LocalDateTime to = plan.getEndAt();
		long total = 0;

		barList = new ArrayList<GanttBar>();
		tickList = new ArrayList<GanttTick>();
		nowLeft = null;
		for (EventTask task : taskList) {
			from = task.getStartAt().isBefore(from) ? task.getStartAt()
					: from;
			to = task.getEndAt().isAfter(to) ? task.getEndAt() : to;
		}
		total = Math.max(1, Duration.between(from, to).toMinutes());
		bandLeft = percent(from, plan.getStartAt(), total);
		bandWidth = percent(plan.getStartAt(), plan.getEndAt(), total);
		for (EventTask task : taskList) {
			if (mineOnly && !(getCurrentUserId() != null
					&& getCurrentUserId().equals(task.getAssigneeId()))) {
				continue;
			}
			barList.add(newBar(task, from, total));
		}
		buildTicks(from, to, total);
		if (!LocalDateTime.now().isBefore(from)
				&& !LocalDateTime.now().isAfter(to)) {
			nowLeft = percent(from, LocalDateTime.now(), total);
		}
	}

	private GanttBar newBar(EventTask task, LocalDateTime from, long total) {
		GanttBar bar = new GanttBar(task);
		String name = assigneeName(task.getAssigneeId());
		boolean late = !IConstants.TASK_DONE.equals(task.getStatus())
				&& task.getEndAt().isBefore(LocalDateTime.now());
		String title = task.getTitle();
		int close = title.indexOf("] ");

		if (title.startsWith("[") && close > 0) {
			bar.groupName = title.substring(1, close);
			bar.shortTitle = title.substring(close + 2);
		} else {
			bar.shortTitle = title;
		}
		bar.leftText = percent(from, task.getStartAt(), total);
		bar.widthText = percent(task.getStartAt(), task.getEndAt(), total);
		bar.styleName = (late ? "late " : "") + task.getStatus()
				.toLowerCase(Locale.ROOT);
		bar.groupStyleName = groupStyle(bar.groupName);
		bar.assigneeName = name.isEmpty() ? NONE_NAME : name;
		bar.initials = name.isEmpty() ? "?" : initials(name);
		bar.avatarUrl = task.getAssigneeId() == null ? null
				: assigneeAvatarMap.get(task.getAssigneeId());
		bar.unassigned = task.getAssigneeId() == null;
		bar.timeText = task.getStartAt().format(TIME_FORMAT) + " → "
				+ task.getEndAt().format(TIME_FORMAT);
		bar.mine = getCurrentUserId() != null
				&& getCurrentUserId().equals(task.getAssigneeId());
		return bar;
	}

	private String groupStyle(String groupName) {
		String normalized = Normalizer.normalize(groupName,
				Normalizer.Form.NFD).replaceAll("\\p{M}", "")
				.toLowerCase(Locale.ROOT);

		if (normalized.contains("hau can")) {
			return "group-logistics";
		}
		if (normalized.contains("ky thuat")) {
			return "group-technical";
		}
		if (normalized.contains("don tiep")) {
			return "group-welcome";
		}
		if (normalized.contains("am thuc")) {
			return "group-catering";
		}
		return "group-general";
	}

	private void buildTicks(LocalDateTime from, LocalDateTime to,
			long total) {
		boolean byHour = Duration.between(from, to).toHours() <= 48;
		ChronoUnit unit = byHour ? ChronoUnit.HOURS : ChronoUnit.DAYS;
		long span = unit.between(from, to) + 1;
		long step = Math.max(1, (span + MAX_TICK - 1) / MAX_TICK);
		LocalDateTime tick = from.truncatedTo(unit);

		while (!tick.isAfter(to)) {
			if (!tick.isBefore(from)) {
				tickList.add(new GanttTick(tick.format(byHour ? HOUR_FORMAT
						: DAY_FORMAT), percent(from, tick, total)));
			}
			tick = tick.plus(step, unit);
		}
	}

	private String percent(LocalDateTime from, LocalDateTime to,
			long total) {
		double rate = Duration.between(from, to).toMinutes() * 100.0 / total;

		return String.format(Locale.ROOT, "%.2f%%", Math.max(0, rate));
	}

	private String initials(String name) {
		String[] partArray = name.trim().split("\\s+");
		String last = partArray[partArray.length - 1];

		if (partArray.length == 1) {
			return last.substring(0, Math.min(2, last.length()))
					.toUpperCase(Locale.ROOT);
		}
		return (partArray[partArray.length - 2].substring(0, 1)
				+ last.substring(0, 1)).toUpperCase(Locale.ROOT);
	}

	private EventTask findTaskAt(boolean upcoming) {
		LocalDateTime now = LocalDateTime.now();
		EventTask selected = null;

		for (EventTask task : getTaskList()) {
			if (IConstants.TASK_DONE.equals(task.getStatus())) {
				continue;
			}
			if (upcoming && task.getStartAt().isAfter(now)
					&& (selected == null || task.getStartAt()
					.isBefore(selected.getStartAt()))) {
				selected = task;
			}
			if (!upcoming && !task.getStartAt().isAfter(now)
					&& !task.getEndAt().isBefore(now)
					&& (selected == null || task.getEndAt()
					.isBefore(selected.getEndAt()))) {
				selected = task;
			}
		}
		return selected;
	}


	// Getters and Setters ----------------------------------------

	/** @return true nếu điều hành phụ trách được thêm, sửa, xóa công việc */
	public boolean isCanEdit() {
		return (eventController.isApproved() || eventController.isPreparing())
				&& eventController.isOwner();
	}

	public EventTask getCurrentTask() {
		return findTaskAt(false);
	}

	public EventTask getNextTask() {
		return findTaskAt(true);
	}

	public List<EventTask> getUpcomingTaskList() {
		LocalDateTime now = LocalDateTime.now();
		List<EventTask> upcoming = new ArrayList<EventTask>();
		EventTask next = findTaskAt(true);

		for (EventTask task : getTaskList()) {
			if (!IConstants.TASK_DONE.equals(task.getStatus())
					&& task.getStartAt().isAfter(now)
					&& (next == null || !task.getTaskId().equals(
							next.getTaskId()))) {
				upcoming.add(task);
			}
		}
		return upcoming;
	}

	public List<EventTask> getOverdueTaskList() {
		LocalDateTime now = LocalDateTime.now();
		List<EventTask> overdue = new ArrayList<EventTask>();

		for (EventTask task : getTaskList()) {
			if (!IConstants.TASK_DONE.equals(task.getStatus())
					&& task.getEndAt().isBefore(now)) {
				overdue.add(task);
			}
		}
		return overdue;
	}

	public String assigneeAvatarUrl(Integer userId) {
		ensureLoaded();
		return userId == null ? null : assigneeAvatarMap.get(userId);
	}

	/** @return Phần trăm công việc đã xong, 0 đến 100 */
	public int getDonePercent() {
		int done = 0;

		for (EventTask task : getTaskList()) {
			if (IConstants.TASK_DONE.equals(task.getStatus())) {
				done++;
			}
		}
		return taskList.isEmpty() ? 0 : done * 100 / taskList.size();
	}

	/** @return Chữ giữa vòng tròn tiến độ, ví dụ "67%" */
	public String getDoneText() {
		return getDonePercent() + "%";
	}

	/** @return Các phần của vòng tròn tiến độ: chưa làm, đang làm, xong */
	public List<ChartSlice> getStatusSliceList() {
		int[] countArray = new int[3];
		String[] codeArray = {IConstants.TASK_TODO, IConstants.TASK_DOING,
			IConstants.TASK_DONE};
		String[] styleArray = {"todo", "doing", "done"};
		List<ChartSlice> sliceList = new ArrayList<ChartSlice>();

		for (EventTask task : getTaskList()) {
			for (int i = 0; i < codeArray.length; i++) {
				if (codeArray[i].equals(task.getStatus())) {
					countArray[i]++;
				}
			}
		}
		for (int i = 0; i < codeArray.length; i++) {
			sliceList.add(new ChartSlice(taskStatusLabel(codeArray[i]),
					styleArray[i], BigDecimal.valueOf(countArray[i])));
		}
		ChartSlice.layoutDonut(sliceList);
		return sliceList;
	}

	/** @return Tải công việc của từng người (thanh đã xong / còn lại) */
	public List<StaffLoad> getStaffLoadList() {
		Map<String, StaffLoad> loadMap = new LinkedHashMap<String, StaffLoad>();
		int max = 1;
		List<StaffLoad> loadList = null;

		for (EventTask task : getTaskList()) {
			String name = assigneeName(task.getAssigneeId());
			StaffLoad load = null;

			name = name.isEmpty() ? NONE_NAME : name;
			load = loadMap.get(name);
			if (load == null) {
				load = new StaffLoad(name, NONE_NAME.equals(name) ? "?"
						: initials(name));
				loadMap.put(name, load);
			}
			load.total++;
			load.done += IConstants.TASK_DONE.equals(task.getStatus()) ? 1 : 0;
			max = Math.max(max, load.total);
		}
		loadList = new ArrayList<StaffLoad>(loadMap.values());
		for (StaffLoad load : loadList) {
			load.doneText = String.format(Locale.ROOT, "%.1f%%",
					load.done * 100.0 / max);
			load.totalText = String.format(Locale.ROOT, "%.1f%%",
					load.total * 100.0 / max);
		}
		return loadList;
	}

	/** @return Số việc chưa phân công người phụ trách */
	public int getUnassignedCount() {
		int count = 0;

		for (EventTask task : getTaskList()) {
			count += task.getAssigneeId() == null ? 1 : 0;
		}
		return count;
	}

	/** @return Chữ tiến độ ngắn, ví dụ "3/12 việc đã xong" */
	public String getDoneSummary() {
		int done = 0;

		for (EventTask task : getTaskList()) {
			done += IConstants.TASK_DONE.equals(task.getStatus()) ? 1 : 0;
		}
		return done + "/" + taskList.size() + " việc đã xong";
	}

	/** @return true nếu có việc chưa phân công người phụ trách */
	public boolean isHasUnassigned() {
		for (EventTask task : getTaskList()) {
			if (task.getAssigneeId() == null) {
				return true;
			}
		}
		return false;
	}

	/** @return Công việc đang mở ở khung chi tiết, null nếu chưa chọn */
	public EventTask getSelectedTask() {
		for (EventTask task : getTaskList()) {
			if (task.getTaskId().equals(selectedTaskId)) {
				return task;
			}
		}
		return null;
	}

	/** @return Thanh tương ứng công việc đang mở (để hiện nhóm, giờ) */
	public GanttBar getSelectedBar() {
		for (GanttBar bar : getBarList()) {
			if (bar.getTask().getTaskId().equals(selectedTaskId)) {
				return bar;
			}
		}
		return null;
	}

	public List<EventTask> getTaskList() {
		ensureLoaded();
		return taskList;
	}

	public List<GanttBar> getBarList() {
		ensureLoaded();
		return barList;
	}

	public List<GanttTick> getTickList() {
		ensureLoaded();
		return tickList;
	}

	public List<UserAccount> getAssigneeList() {
		ensureLoaded();
		return assigneeList;
	}

	public String getBandLeft() {
		return bandLeft;
	}

	public String getBandWidth() {
		return bandWidth;
	}

	public String getNowLeft() {
		return nowLeft;
	}

	public EventTask getUpdateTask() {
		return updateTask;
	}

	public Integer getSelectedAssigneeId() {
		return selectedAssigneeId;
	}

	public void setSelectedAssigneeId(Integer selectedAssigneeId) {
		this.selectedAssigneeId = selectedAssigneeId;
	}

	public boolean getMineOnly() {
		return mineOnly;
	}

	public void setMineOnly(boolean mineOnly) {
		this.mineOnly = mineOnly;
	}

	public boolean getShowEdit() {
		return showEdit;
	}


	// Nested classes ---------------------------------------------

	/**
	 * Một thanh công việc trên timeline kèm vị trí và màu.
	 * @author Nhóm event
	 */
	public static class GanttBar implements Serializable {

		private static final long serialVersionUID = 1L;

		private EventTask task;
		private String shortTitle = "";
		private String groupName = "";
		private String leftText = "0%";
		private String widthText = "0%";
		private String styleName = "";
		private String groupStyleName = "";
		private String assigneeName = "";
		private String initials = "";
		private String avatarUrl;
		private String timeText = "";
		private boolean mine;
		private boolean unassigned;

		/**
		 * Tạo một thanh
		 * @author Nhóm event
		 * @param task Công việc
		 */
		public GanttBar(EventTask task) {
			this.task = task;
		}

		public EventTask getTask() {
			return task;
		}

		public String getShortTitle() {
			return shortTitle;
		}

		public String getGroupAssigneeLabel() {
			return groupName.isEmpty() ? assigneeName
					: groupName + " · " + assigneeName;
		}

		public String getGroupName() {
			return groupName;
		}

		public String getLeftText() {
			return leftText;
		}

		public String getWidthText() {
			return widthText;
		}

		public String getStyleName() {
			return styleName;
		}

		public String getGroupStyleName() {
			return groupStyleName;
		}

		public String getAssigneeName() {
			return assigneeName;
		}

		public String getInitials() {
			return initials;
		}

		public String getAvatarUrl() {
			return avatarUrl;
		}

		public String getTimeText() {
			return timeText;
		}

		public boolean isMine() {
			return mine;
		}

		public boolean isUnassigned() {
			return unassigned;
		}
	}

	/**
	 * Một vạch chia thời gian ở trục của timeline.
	 * @author Nhóm event
	 */
	public static class GanttTick implements Serializable {

		private static final long serialVersionUID = 1L;

		private String label;
		private String leftText;

		/**
		 * Tạo một vạch chia
		 * @author Nhóm event
		 * @param label Nhãn (giờ hoặc ngày)
		 * @param leftText Vị trí tính từ lề trái, dạng phần trăm
		 */
		public GanttTick(String label, String leftText) {
			this.label = label;
			this.leftText = leftText;
		}

		public String getLabel() {
			return label;
		}

		public String getLeftText() {
			return leftText;
		}
	}

	/**
	 * Tải công việc của một người: phần đã xong và tổng số việc.
	 * @author Nhóm event
	 */
	public static class StaffLoad implements Serializable {

		private static final long serialVersionUID = 1L;

		private String name;
		private String initials;
		private String doneText = "0%";
		private String totalText = "0%";
		private int total;
		private int done;

		/**
		 * Tạo một dòng tải công việc
		 * @author Nhóm event
		 * @param name Tên người phụ trách
		 * @param initials Chữ cái viết tắt
		 */
		public StaffLoad(String name, String initials) {
			this.name = name;
			this.initials = initials;
		}

		public String getName() {
			return name;
		}

		public String getInitials() {
			return initials;
		}

		public String getDoneText() {
			return doneText;
		}

		public String getTotalText() {
			return totalText;
		}

		public int getTotal() {
			return total;
		}

		public int getDone() {
			return done;
		}
	}
}
