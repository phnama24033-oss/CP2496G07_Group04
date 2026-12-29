//--------------------------- MAIN ---------------------------//
//  Filename	:	WorkItem.java
//  Purpose		:	Một việc trên thời khóa biểu của nhân viên
//  Create date	:	27/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.service;

import com.antravel.common.IConstants;
import com.antravel.entity.Departure;
import com.antravel.entity.EventTask;
import com.antravel.event.service.AssignedEventTaskView;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Một việc của nhân viên: chuyến tour được phân công hoặc công việc sự kiện
 * được giao. Gộp hai nguồn về cùng một dạng để vẽ chung một lịch.
 * @author Project Team
 */
public final class WorkItem implements Serializable {

	private static final long serialVersionUID = 1L;

	/** Nguồn của việc. */
	public enum Kind { TOUR, EVENT }

	/** Trạng thái chung cho cả chuyến tour và công việc sự kiện. */
	public enum State { UPCOMING, RUNNING, DONE }

	private final Kind kind;
	private final State state;
	private final Integer recordId;
	private final String title;
	private final String detail;
	private final LocalDateTime startAt;
	private final LocalDateTime endAt;

	private WorkItem(Kind kind, State state, Integer recordId, String title,
			String detail, LocalDateTime startAt, LocalDateTime endAt) {
		this.kind = kind;
		this.state = state;
		this.recordId = recordId;
		this.title = title;
		this.detail = detail;
		this.startAt = startAt;
		this.endAt = endAt;
	}

	/**
	 * @param departure Chuyến được phân công
	 * @param tourName Tên tour
	 * @return Việc trên lịch
	 */
	static WorkItem of(Departure departure, String tourName) {
		return new WorkItem(Kind.TOUR,
				stateOf(departure.getStatus(), IConstants.DEPARTURE_RUNNING,
						IConstants.DEPARTURE_FINISHED),
				departure.getDepartureId(), tourName,
				departure.getMeetingPoint(), departure.getStartAt(),
				departure.getEndAt());
	}

	/**
	 * @param view Công việc sự kiện được giao
	 * @return Việc trên lịch
	 */
	static WorkItem of(AssignedEventTaskView view) {
		EventTask task = view.getTask();
		return new WorkItem(Kind.EVENT,
				stateOf(task.getStatus(), IConstants.TASK_DOING,
						IConstants.TASK_DONE),
				view.getEventId(), task.getTitle(), view.getEventName(),
				task.getStartAt(), task.getEndAt());
	}

	private static State stateOf(String status, String running, String done) {
		if (done.equals(status)) {
			return State.DONE;
		}
		return running.equals(status) ? State.RUNNING : State.UPCOMING;
	}

	/**
	 * @param from Đầu khoảng
	 * @param to Cuối khoảng, không bao gồm
	 * @return true nếu việc có phần nằm trong khoảng
	 */
	public boolean overlaps(LocalDateTime from, LocalDateTime to) {
		return startAt.isBefore(to) && endAt.isAfter(from);
	}

	public Kind getKind() {
		return kind;
	}

	public State getState() {
		return state;
	}

	/**
	 * @return true nếu là chuyến tour, false nếu là công việc sự kiện
	 */
	public boolean isTour() {
		return kind == Kind.TOUR;
	}

	/**
	 * @return Mã chuyến hoặc mã sự kiện
	 */
	public Integer getRecordId() {
		return recordId;
	}

	/**
	 * @return Tên tour hoặc tên công việc
	 */
	public String getTitle() {
		return title;
	}

	/**
	 * @return Điểm tập trung của chuyến hoặc tên sự kiện
	 */
	public String getDetail() {
		return detail;
	}

	public LocalDateTime getStartAt() {
		return startAt;
	}

	public LocalDateTime getEndAt() {
		return endAt;
	}
}
