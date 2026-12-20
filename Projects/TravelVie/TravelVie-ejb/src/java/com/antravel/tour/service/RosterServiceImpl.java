//--------------------------- MAIN ---------------------------//
//  Filename	:	RosterServiceImpl.java
//  Purpose		:	Cai dat RosterService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:	16/12/2026
//  Content		:	Cài findAssignments, findSchedule cho SOS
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
		return em.createQuery("SELECT a FROM TripAssignment a"
				+ " WHERE a.departureId = :id", TripAssignment.class)
				.setParameter("id", departureId)
				.getResultList();
	}

	@Override
	public List<Departure> findSchedule(Integer userId) {
		return em.createQuery("SELECT d FROM Departure d WHERE d.departureId IN"
				+ " (SELECT a.departureId FROM TripAssignment a"
				+ " WHERE a.userId = :user) ORDER BY d.startAt DESC",
				Departure.class)
				.setParameter("user", userId)
				.getResultList();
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
