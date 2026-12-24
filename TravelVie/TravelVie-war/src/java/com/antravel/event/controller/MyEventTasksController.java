package com.antravel.event.controller;

import com.antravel.common.BaseController;
import com.antravel.common.IConstants;
import com.antravel.entity.EventTask;
import com.antravel.event.service.AssignedEventTaskView;
import com.antravel.event.service.EventTaskService;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Cross-event task list for the signed-in employee.
 * @author Project Team
 */
@Named
@ViewScoped
public class MyEventTasksController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	@EJB
	private EventTaskService eventTaskService;

	private List<AssignedEventTaskView> taskList =
			new ArrayList<AssignedEventTaskView>();

	@PostConstruct
	public void load() {
		reload();
	}

	public void reload() {
		if (getCurrentUserId() == null) {
			taskList = new ArrayList<AssignedEventTaskView>();
			return;
		}
		taskList = eventTaskService.findMyTasks(getCurrentUserId());
	}

	public void updateProgress(AssignedEventTaskView assignment,
			String status) {
		EventTask task = assignment == null ? null : assignment.getTask();

		if (task == null || !canProgress(assignment)) {
			addError("Không thể cập nhật công việc này.");
			return;
		}
		if (runAction(() -> eventTaskService.updateProgress(task.getTaskId(),
				status, getCurrentUserId()), "Đã cập nhật tiến độ.")) {
			reload();
		}
	}

	public boolean canProgress(AssignedEventTaskView assignment) {
		if (assignment == null || assignment.getTask() == null) {
			return false;
		}
		String status = assignment.getEventStatus();
		return IConstants.EVENT_PREPARING.equals(status)
				|| IConstants.EVENT_RUNNING.equals(status);
	}

	public boolean isOverdue(AssignedEventTaskView assignment) {
		return assignment != null && assignment.getTask() != null
				&& !IConstants.TASK_DONE.equals(
						assignment.getTask().getStatus())
				&& assignment.getTask().getEndAt() != null
				&& assignment.getTask().getEndAt()
						.isBefore(LocalDateTime.now());
	}

	public String statusLabel(String status) {
		if (IConstants.EVENT_RUNNING.equals(status)) {
			return "Đang diễn ra";
		}
		if (IConstants.EVENT_PREPARING.equals(status)) {
			return "Đang chuẩn bị";
		}
		if (IConstants.EVENT_COMPLETED.equals(status)) {
			return "Đã hoàn thành";
		}
		return "Đã duyệt";
	}

	public List<AssignedEventTaskView> getTaskList() {
		return taskList;
	}
}
