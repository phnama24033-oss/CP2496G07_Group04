//--------------------------- MAIN ---------------------------//
//  Filename	:	EventTaskServiceImpl.java
//  Purpose		:	Cai dat EventTaskService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	14/12/2026
//  Content		:	Cài đặt timeline, phân công, tiến độ
//  ChangedSign	:	@event
package com.antravel.event.service;

import com.antravel.account.service.AccountService;
import com.antravel.common.IConstants;
import com.antravel.entity.EventPlan;
import com.antravel.entity.EventTask;
import com.antravel.entity.UserAccount;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.util.List;

/**
 * Cài đặt EventTaskService: lập timeline, phân công nhân viên phụ trách và
 * cập nhật tiến độ. Chỉ làm được sau khi kế hoạch đã được duyệt.
 * @author Project Team
 */
@Stateless
public class EventTaskServiceImpl extends AbstractEventService
		implements EventTaskService {

	private static final int MAX_TITLE_LENGTH = 200;
	private static final List<String> TASK_STATUS_LIST = List.of(
			IConstants.TASK_TODO, IConstants.TASK_DOING,
			IConstants.TASK_DONE);
	private static final List<String> ASSIGNEE_ROLE_LIST = List.of(
			IConstants.ROLE_OPERATOR, IConstants.ROLE_GUIDE,
			IConstants.ROLE_ACCOUNTANT, IConstants.ROLE_TOUR_CREATOR);

	@EJB
	private AccountService accountService;


	// Methods ---------------------------------------------------

	@Override
	public EventTask addTask(EventTask task) {
		EventPlan plan = null;
		EventTask target = null;
		String title = null;

		check(task != null, "Thiếu thông tin công việc.");
		plan = requireEvent(task.getEventId());
		checkStatus(plan, EXECUTION_STATUS_LIST,
				"Chỉ lập timeline sau khi kế hoạch được duyệt.");
		title = task.getTitle() == null ? "" : task.getTitle().trim();
		check(!title.isEmpty() && title.length() <= MAX_TITLE_LENGTH,
				"Tên công việc không được trống và tối đa "
				+ MAX_TITLE_LENGTH + " ký tự.");
		check(task.getStartAt() != null && task.getEndAt() != null
				&& task.getEndAt().isAfter(task.getStartAt()),
				"Thời gian kết thúc phải sau thời gian bắt đầu.");
		checkAssignee(task.getAssigneeId());
		if (task.getTaskId() == null) {
			target = new EventTask();
			target.setEventId(plan.getEventId());
			target.setStatus(IConstants.TASK_TODO);
			em.persist(target);
		} else {
			target = requireTask(task.getTaskId());
			check(target.getEventId().equals(plan.getEventId()),
					"Công việc không thuộc sự kiện này.");
			check(!IConstants.TASK_DONE.equals(target.getStatus()),
					"Công việc đã hoàn thành, không sửa được.");
		}
		target.setTitle(title);
		target.setStartAt(task.getStartAt());
		target.setEndAt(task.getEndAt());
		target.setAssigneeId(task.getAssigneeId());
		return target;
	}

	@Override
	public void deleteTask(Integer taskId) {
		EventTask task = requireTask(taskId);

		checkStatus(requireEvent(task.getEventId()), EXECUTION_STATUS_LIST,
				"Chỉ sửa timeline khi sự kiện chưa kết thúc.");
		check(IConstants.TASK_TODO.equals(task.getStatus()),
				"Chỉ xóa được công việc chưa bắt đầu.");
		em.remove(task);
	}

	@Override
	public void assignTask(Integer taskId, Integer assigneeId) {
		EventTask task = requireTask(taskId);

		checkStatus(requireEvent(task.getEventId()), EXECUTION_STATUS_LIST,
				"Chỉ phân công khi sự kiện chưa kết thúc.");
		check(assigneeId != null, "Hãy chọn người phụ trách.");
		check(!IConstants.TASK_DONE.equals(task.getStatus()),
				"Công việc đã hoàn thành, không đổi người phụ trách.");
		checkAssignee(assigneeId);
		task.setAssigneeId(assigneeId);
	}

	@Override
	public void updateProgress(Integer taskId, String status) {
		EventTask task = requireTask(taskId);

		checkStatus(requireEvent(task.getEventId()), LIVE_STATUS_LIST,
				"Chỉ cập nhật tiến độ khi sự kiện đang chuẩn bị hoặc "
				+ "đang tổ chức.");
		check(status != null && TASK_STATUS_LIST.contains(status),
				"Trạng thái công việc không hợp lệ.");
		check(task.getAssigneeId() != null || IConstants.TASK_TODO
				.equals(status), "Hãy phân công người phụ trách trước.");
		task.setStatus(status);
	}

	@Override
	public List<EventTask> findTasks(Integer eventId) {
		return em.createQuery("SELECT t FROM EventTask t "
				+ "WHERE t.eventId = :eventId "
				+ "ORDER BY t.startAt, t.taskId", EventTask.class)
				.setParameter("eventId", eventId).getResultList();
	}


	// Private methods -------------------------------------------

	private EventTask requireTask(Integer taskId) {
		check(taskId != null, "Thiếu mã công việc.");
		return require(EventTask.class, taskId,
				"Không tìm thấy công việc.");
	}

	/**
	 * Người phụ trách (nếu có) phải là nhân viên đang hoạt động.
	 * @author Project Team
	 * @param assigneeId Mã người phụ trách, null nếu chưa phân công
	 */
	private void checkAssignee(Integer assigneeId) {
		UserAccount user = null;

		if (assigneeId == null) {
			return;
		}
		user = accountService.findUser(assigneeId);
		check(user != null && ASSIGNEE_ROLE_LIST.contains(user.getRoleName())
				&& IConstants.USER_ACTIVE.equals(user.getStatus()),
				"Người phụ trách phải là nhân viên đang hoạt động.");
	}
}
