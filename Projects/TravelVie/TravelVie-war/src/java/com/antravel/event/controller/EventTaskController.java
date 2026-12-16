//--------------------------- MAIN ---------------------------//
//  Filename	:	EventTaskController.java
//  Purpose		:	Backing bean cua timeline, phân công, tiến độ
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	14/12/2026
//  Content		:	Lập timeline, phân công, theo dõi tiến độ
//  ChangedSign	:	@event
package com.antravel.event.controller;

import com.antravel.account.service.AccountService;
import com.antravel.common.BaseController;
import com.antravel.common.IConstants;
import com.antravel.entity.EventTask;
import com.antravel.entity.UserAccount;
import com.antravel.event.service.EventTaskService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Backing bean: Timeline, phân công, tiến độ sự kiện. Danh sách chỉ nạp khi
 * trang cần dùng (gọi invalidate() để nạp lại ở lần hiển thị kế tiếp).
 * @author Project Team
 */
@Named
@ViewScoped
public class EventTaskController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final String[] ASSIGNEE_ROLES = {
		IConstants.ROLE_OPERATOR, IConstants.ROLE_GUIDE,
		IConstants.ROLE_ACCOUNTANT};

	// Private variables ---------------------------------------------

	@EJB
	private EventTaskService eventTaskService;

	@EJB
	private AccountService accountService;

	@Inject
	private EventController eventController;

	private List<EventTask> taskList = new ArrayList<EventTask>();
	private List<UserAccount> assigneeList = new ArrayList<UserAccount>();
	private Map<Integer, String> assigneeNameMap =
			new HashMap<Integer, String>();
	private EventTask updateTask = new EventTask();
	private boolean showEdit;
	private boolean loaded;


	// Constructors -------------------------------------------------

	public EventTaskController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------

	/**
	 * Khi người dùng nhấn nút Thêm mốc
	 * @author Project Team
	 */
	public void preAddTask() {
		updateTask = new EventTask();
		updateTask.setEventId(eventController.getEventId());
		updateTask.setStartAt(eventController.getEvent().getStartAt());
		updateTask.setEndAt(eventController.getEvent().getStartAt()
				.plusHours(1));
		showEdit = true;
	}

	/**
	 * Khi người dùng nhấn nút Sửa mốc
	 * @author Project Team
	 * @param task Dòng được chọn
	 */
	public void preEditTask(EventTask task) {
		// Sửa trên bản sao để bấm Hủy thì dòng trong bảng không bị đổi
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
	 * Khi người dùng nhấn nút Lưu mốc
	 * @author Project Team
	 */
	public void actionSaveTask() {
		boolean saved = runAction(() -> eventTaskService.addTask(updateTask),
				"Đã lưu công việc vào timeline.");

		if (saved) {
			showEdit = false;
		}
		invalidate();
	}

	/**
	 * Khi người dùng nhấn nút Hủy ở biểu mẫu
	 * @author Project Team
	 */
	public void actionCancelEdit() {
		showEdit = false;
	}

	/**
	 * Khi người dùng nhấn nút Xóa mốc
	 * @author Project Team
	 * @param task Dòng được chọn
	 */
	public void actionDeleteTask(EventTask task) {
		runAction(() -> eventTaskService.deleteTask(task.getTaskId()),
				"Đã xóa công việc.");
		invalidate();
	}

	/**
	 * Khi người dùng đổi người phụ trách ở bảng
	 * @author Project Team
	 * @param task Dòng được chọn (đã mang người phụ trách mới)
	 */
	public void actionAssign(EventTask task) {
		runAction(() -> eventTaskService.assignTask(task.getTaskId(),
				task.getAssigneeId()), "Đã phân công.");
		invalidate();
	}

	/**
	 * Khi người dùng cập nhật tiến độ công việc
	 * @author Project Team
	 * @param task Dòng được chọn
	 * @param status Trạng thái mới
	 */
	public void actionProgress(EventTask task, String status) {
		runAction(() -> eventTaskService.updateProgress(task.getTaskId(),
				status), null);
		invalidate();
	}


	// Methods ---------------------------------------------------

	/**
	 * Đánh dấu cần nạp lại danh sách ở lần hiển thị kế tiếp.
	 * @author Project Team
	 */
	public void invalidate() {
		loaded = false;
	}

	/**
	 * Tên tiếng Việt của trạng thái công việc
	 * @author Project Team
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
	 * Tên nhân viên theo mã
	 * @author Project Team
	 * @param userId Mã nhân viên
	 * @return Họ tên, rỗng nếu chưa phân công
	 */
	public String assigneeName(Integer userId) {
		String name = null;

		getTaskList();
		name = userId == null ? null : assigneeNameMap.get(userId);
		return name == null ? "" : name;
	}

	private void ensureLoaded() {
		if (loaded) {
			return;
		}
		loaded = true;
		if (eventController.getEventId() == null) {
			taskList = new ArrayList<EventTask>();
			return;
		}
		taskList = eventTaskService.findTasks(eventController.getEventId());
		assigneeList = new ArrayList<UserAccount>();
		for (String role : ASSIGNEE_ROLES) {
			for (UserAccount user : accountService.findUsers(role)) {
				assigneeNameMap.put(user.getUserId(), user.getFullName());
				if (IConstants.USER_ACTIVE.equals(user.getStatus())) {
					assigneeList.add(user);
				}
			}
		}
	}


	// Getters and Setters ----------------------------------------

	/** @return true nếu được lập và sửa timeline, phân công */
	public boolean isCanEdit() {
		return (eventController.isApproved() || eventController.isPreparing()
				|| eventController.isRunning()) && eventController.isOwner();
	}

	/** @return true nếu được cập nhật tiến độ */
	public boolean isCanProgress() {
		return (eventController.isPreparing() || eventController.isRunning())
				&& eventController.isOwner();
	}

	/** @return Số công việc đã xong */
	public int getDoneCount() {
		int count = 0;

		for (EventTask task : getTaskList()) {
			if (IConstants.TASK_DONE.equals(task.getStatus())) {
				count++;
			}
		}
		return count;
	}

	/** @return Phần trăm công việc đã xong (0 nếu chưa có công việc) */
	public int getDonePercent() {
		int total = getTaskList().size();

		return total == 0 ? 0 : getDoneCount() * 100 / total;
	}

	public List<EventTask> getTaskList() {
		ensureLoaded();
		return taskList;
	}

	public List<UserAccount> getAssigneeList() {
		ensureLoaded();
		return assigneeList;
	}

	public EventTask getUpdateTask() {
		return updateTask;
	}

	public boolean getShowEdit() {
		return showEdit;
	}
}
