//--------------------------- MAIN ---------------------------//
//  Filename	:	EventTaskServiceImpl.java
//  Purpose		:	Cai dat EventTaskService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.event.service;

import com.antravel.common.AbstractService;
import com.antravel.entity.EventTask;
import jakarta.ejb.Stateless;
import java.util.List;

/**
 * Cài đặt EventTaskService. Người phụ trách module event viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class EventTaskServiceImpl extends AbstractService
		implements EventTaskService {

	// Methods ---------------------------------------------------

	@Override
	public EventTask addTask(EventTask task) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void assignTask(Integer taskId, Integer assigneeId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void updateProgress(Integer taskId, String status) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<EventTask> findTasks(Integer eventId) {
		// Implementation go here
		throw notImplemented();
	}
}
