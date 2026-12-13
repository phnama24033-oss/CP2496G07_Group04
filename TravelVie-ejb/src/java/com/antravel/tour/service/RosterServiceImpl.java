//--------------------------- MAIN ---------------------------//
//  Filename	:	RosterServiceImpl.java
//  Purpose		:	Cai dat RosterService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.service;

import com.antravel.common.AbstractService;
import com.antravel.entity.Departure;
import com.antravel.entity.TripAssignment;
import jakarta.ejb.Stateless;
import java.math.BigDecimal;
import java.util.List;

/**
 * Cài đặt RosterService. Người phụ trách module tour viết code trong file này.
 * @author Project Team
 */
@Stateless
public class RosterServiceImpl extends AbstractService
		implements RosterService {

	// Methods ---------------------------------------------------

	@Override
	public List<String> assignStaff(Integer departureId, Integer userId,
			String duty) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void removeStaff(Integer departureId, Integer userId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<TripAssignment> findAssignments(Integer departureId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Departure> findSchedule(Integer userId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<TripAssignment> findHistory(Integer guideId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void updateCommission(Integer departureId, Integer userId,
			BigDecimal commission) {
		// Implementation go here
		throw notImplemented();
	}
}
