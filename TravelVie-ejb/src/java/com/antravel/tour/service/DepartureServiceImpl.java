//--------------------------- MAIN ---------------------------//
//  Filename	:	DepartureServiceImpl.java
//  Purpose		:	Cai dat DepartureService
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
import jakarta.ejb.Stateless;
import java.util.List;

/**
 * Cài đặt DepartureService. Người phụ trách module tour viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class DepartureServiceImpl extends AbstractService
		implements DepartureService {

	// Methods ---------------------------------------------------

	@Override
	public Departure createDeparture(Departure departure, Integer creatorId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Departure> findDepartures(Integer tourId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public Departure findDeparture(Integer departureId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public int countFreeSeats(Integer departureId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void cancelDeparture(Integer departureId, Integer creatorId,
			String reason) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Departure> findRunningTrips(Integer customerId) {
		// Implementation go here
		throw notImplemented();
	}
}
