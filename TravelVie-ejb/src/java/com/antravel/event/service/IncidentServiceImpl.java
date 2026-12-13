//--------------------------- MAIN ---------------------------//
//  Filename	:	IncidentServiceImpl.java
//  Purpose		:	Cai dat IncidentService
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
import com.antravel.entity.EventIncident;
import jakarta.ejb.Stateless;
import java.util.List;

/**
 * Cài đặt IncidentService. Người phụ trách module event viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class IncidentServiceImpl extends AbstractService
		implements IncidentService {

	// Methods ---------------------------------------------------

	@Override
	public EventIncident recordIncident(EventIncident incident) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void resolveIncident(Integer incidentId, String resolution) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<EventIncident> findIncidents(Integer eventId) {
		// Implementation go here
		throw notImplemented();
	}
}
