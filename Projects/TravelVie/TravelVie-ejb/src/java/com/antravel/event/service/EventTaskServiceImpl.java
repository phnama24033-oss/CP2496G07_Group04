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

//--------------------------- EDIT ---------------------------//
//  Editor		:	Nhóm event
//  Edit date	:	20/12/2026
//  Content		:	Người được giao việc (hướng dẫn viên...) tự cập nhật
//				được tiến độ việc của mình
//  ChangedSign	:	@event
package com.antravel.event.service;

import com.antravel.account.service.AccountService;
import com.antravel.common.IConstants;
import com.antravel.entity.EventPlan;
import com.antravel.entity.EventTask;
import com.antravel.entity.UserAccount;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.time.LocalDate;
import java.util.ArrayList;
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
	private static final List<String> TASK_EDIT_STATUS_LIST = List.of(
			IConstants.EVENT_APPROVED, IConstants.EVENT_PREPARING);
	private static final List<String> ASSIGNEE_ROLE_LIST = List.of(
			IConstants.ROLE_OPERATOR, IConstants.ROLE_GUIDE,
			IConstants.ROLE_ACCOUNTANT, IConstants.ROLE_TOUR_CREATOR);
	private static final List<String> MY_TASK_EVENT_STATUS_LIST = List.of(
			IConstants.EVENT_APPROVED, IConstants.EVENT_PREPARING,
			IConstants.EVENT_RUNNING, IConstants.EVENT_COMPLETED);

	@EJB
	private AccountService accountService;


	// Methods ---------------------------------------------------

	@Override
	public EventTask addTask(EventTask task, Integer actorId) {
		EventPlan plan = null;
		EventTask target = null;
		String title = null;

		check(task != null, "Thiếu thông tin công việc.");
		plan = requireEventForUpdate(task.getEventId());
		requireOperator(plan, actorId,
				"Chỉ điều hành phụ trách được lập timeline.");
		checkStatus(plan, TASK_EDIT_STATUS_LIST,
				"Không thể sửa timeline sau khi sự kiện bắt đầu.");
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
	public void deleteTask(Integer taskId, Integer actorId) {
		EventTask task = requireTask(taskId);
		EventPlan plan = requireEventForUpdate(task.getEventId());

		requireOperator(plan, actorId,
				"Chỉ điều hành phụ trách được xóa công việc.");
		checkStatus(plan, TASK_EDIT_STATUS_LIST,
				"Không thể sửa timeline sau khi sự kiện bắt đầu.");
		check(IConstants.TASK_TODO.equals(task.getStatus()),
				"Chỉ xóa được công việc chưa bắt đầu.");
		em.remove(task);
	}

	@Override
	public void assignTask(Integer taskId, Integer assigneeId,
			Integer actorId) {
		EventTask task = requireTask(taskId);
		EventPlan plan = requireEventForUpdate(task.getEventId());

		requireOperator(plan, actorId,
				"Chỉ điều hành phụ trách được phân công.");
		checkStatus(plan, TASK_EDIT_STATUS_LIST,
				"Không thể phân công lại sau khi sự kiện bắt đầu.");
		check(assigneeId != null, "Hãy chọn người phụ trách.");
		check(!IConstants.TASK_DONE.equals(task.getStatus()),
				"Công việc đã hoàn thành, không đổi người phụ trách.");
		checkAssignee(assigneeId);
		task.setAssigneeId(assigneeId);
	}

	@Override
	public void updateProgress(Integer taskId, String status,
			Integer actorId) {
		EventTask task = requireTask(taskId);
		EventPlan plan = requireEvent(task.getEventId());

		checkStatus(plan, LIVE_STATUS_LIST,
				"Chỉ cập nhật tiến độ khi sự kiện đang chuẩn bị hoặc "
				+ "đang tổ chức.");
		check(actorId != null && (actorId.equals(plan.getOperatorId())
				|| actorId.equals(task.getAssigneeId())),
				"Chỉ điều hành phụ trách hoặc người được giao việc mới "
				+ "cập nhật được tiến độ.");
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

	@Override
	public List<AssignedEventTaskView> findMyTasks(Integer actorId) {
		UserAccount actor = actorId == null ? null
				: em.find(UserAccount.class, actorId);
		List<Object[]> rows = null;
		List<AssignedEventTaskView> result = null;

		check(actor != null && IConstants.USER_ACTIVE.equals(actor.getStatus()),
				"Tài khoản không hợp lệ hoặc đã bị khóa.");
		check(ASSIGNEE_ROLE_LIST.contains(actor.getRoleName())
				|| IConstants.ROLE_ADMIN.equals(actor.getRoleName()),
				"Tài khoản này không thuộc nhóm nhân viên được giao việc.");
		rows = em.createQuery("SELECT t, e, u FROM EventTask t, EventPlan e, "
				+ "UserAccount u "
				+ "WHERE t.eventId = e.eventId "
				+ "AND t.assigneeId = :actorId "
				+ "AND u.userId = t.assigneeId "
				+ "AND e.status IN :statusList "
				+ "ORDER BY t.startAt, t.taskId", Object[].class)
				.setParameter("actorId", actorId)
				.setParameter("statusList", MY_TASK_EVENT_STATUS_LIST)
				.getResultList();
		result = new ArrayList<AssignedEventTaskView>();
		for (Object[] row : rows) {
			result.add(new AssignedEventTaskView((EventTask) row[0],
					(EventPlan) row[1], (UserAccount) row[2]));
		}
		return result;
	}

	@Override
	public List<AssignedEventTaskView> findWorkload(Integer actorId,
			LocalDate fromDate, LocalDate toDate) {
		UserAccount actor = actorId == null ? null
				: em.find(UserAccount.class, actorId);
		boolean admin = actor != null
				&& IConstants.ROLE_ADMIN.equals(actor.getRoleName());
		StringBuilder jpql = new StringBuilder(
				"SELECT t, e, u FROM EventTask t, EventPlan e, UserAccount u "
				+ "WHERE t.eventId = e.eventId "
				+ "AND u.userId = t.assigneeId "
				+ "AND u.status = :active "
				+ "AND t.assigneeId IS NOT NULL "
				+ "AND t.status <> :doneStatus "
				+ "AND e.status IN :statusList "
				+ "AND t.startAt < :toTime AND t.endAt > :fromTime");
		List<Object[]> rows = null;
		List<AssignedEventTaskView> result =
				new ArrayList<AssignedEventTaskView>();

		check(actor != null && IConstants.USER_ACTIVE.equals(actor.getStatus())
				&& (admin || IConstants.ROLE_OPERATOR.equals(
						actor.getRoleName())),
				"Chỉ quản trị viên hoặc điều hành được xem lịch nhân sự.");
		check(fromDate != null && toDate != null && toDate.isAfter(fromDate)
				&& toDate.isBefore(fromDate.plusDays(32)),
				"Khoảng ngày xem lịch nhân sự không hợp lệ.");
		if (!admin) {
			jpql.append(" AND e.operatorId = :operatorId");
		}
		jpql.append(" ORDER BY u.fullName, t.startAt, t.taskId");
		jakarta.persistence.TypedQuery<Object[]> query = em.createQuery(
				jpql.toString(), Object[].class)
				.setParameter("active", IConstants.USER_ACTIVE)
				.setParameter("doneStatus", IConstants.TASK_DONE)
				.setParameter("statusList", List.of(IConstants.EVENT_APPROVED,
						IConstants.EVENT_PREPARING, IConstants.EVENT_RUNNING))
				.setParameter("fromTime", fromDate.atStartOfDay())
				.setParameter("toTime", toDate.atStartOfDay());
		if (!admin) {
			query.setParameter("operatorId", actorId);
		}
		rows = query.getResultList();
		for (Object[] row : rows) {
			result.add(new AssignedEventTaskView((EventTask) row[0],
					(EventPlan) row[1], (UserAccount) row[2]));
		}
		return result;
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
