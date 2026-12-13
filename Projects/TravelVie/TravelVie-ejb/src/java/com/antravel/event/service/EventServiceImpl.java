//--------------------------- MAIN ---------------------------//
//  Filename	:	EventServiceImpl.java
//  Purpose		:	Cai dat EventService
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
import com.antravel.entity.EventPlan;
import jakarta.ejb.Stateless;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Cài đặt EventService. Người phụ trách module event viết code trong file này.
 * @author Project Team
 */
@Stateless
public class EventServiceImpl extends AbstractService
		implements EventService {

	// Methods ---------------------------------------------------

	@Override
	public EventPlan createEvent(EventPlan plan) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public boolean checkVenueFree(Integer placeId, LocalDateTime fromTime,
			LocalDateTime toTime) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void chooseVenue(Integer eventId, Integer placeId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void submitPlan(Integer eventId, Integer operatorId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void reviewPlan(Integer eventId, Integer reviewerId,
			boolean approved, String note) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void changeStatus(Integer eventId, String status) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void completeEvent(Integer eventId, String summaryNote) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<EventPlan> findEvents(Integer operatorId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public EventPlan findEvent(Integer eventId) {
		// Implementation go here
		throw notImplemented();
	}
}
