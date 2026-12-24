package com.antravel.event.service;

import com.antravel.entity.EventPlan;
import com.antravel.entity.EventTask;
import com.antravel.entity.UserAccount;
import java.io.Serializable;

/**
 * Minimal event and task data for an employee's assigned-work list.
 * @author Project Team
 */
public class AssignedEventTaskView implements Serializable {

	private static final long serialVersionUID = 1L;

	private final EventTask task;
	private final Integer eventId;
	private final String eventName;
	private final String eventStatus;
	private final Integer assigneeId;
	private final String assigneeName;
	private final String avatarUrl;

	public AssignedEventTaskView(EventTask task, EventPlan event,
			UserAccount assignee) {
		this.task = task;
		this.eventId = event.getEventId();
		this.eventName = event.getEventName();
		this.eventStatus = event.getStatus();
		this.assigneeId = assignee.getUserId();
		this.assigneeName = assignee.getFullName();
		this.avatarUrl = assignee.getAvatarUrl();
	}

	public EventTask getTask() {
		return task;
	}

	public Integer getEventId() {
		return eventId;
	}

	public String getEventName() {
		return eventName;
	}

	public String getEventStatus() {
		return eventStatus;
	}

	public Integer getAssigneeId() {
		return assigneeId;
	}

	public String getAssigneeName() {
		return assigneeName;
	}

	public String getAvatarUrl() {
		return avatarUrl;
	}
}
