//--------------------------- MAIN ---------------------------//
//  Filename	:	DepartureServiceImpl.java
//  Purpose		:	Cai dat DepartureService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:	16/12/2026
//  Content		:	Cài findDeparture, findRunningTrips cho SOS
//  ChangedSign	:
package com.antravel.tour.service;

import com.antravel.booking.service.BookingService;
import com.antravel.common.AbstractService;
import com.antravel.common.IConstants;
import com.antravel.entity.Departure;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import java.util.ArrayList;
import java.util.List;

/**
 * Cài đặt DepartureService. Người phụ trách module tour viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class DepartureServiceImpl extends AbstractService
		implements DepartureService {

	@EJB
	private BookingService bookingService;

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
		return require(Departure.class, departureId, "Không tìm thấy chuyến");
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
		List<Departure> running = em.createQuery("SELECT d FROM Departure d"
				+ " WHERE d.status = :status ORDER BY d.startAt DESC",
				Departure.class)
				.setParameter("status", IConstants.DEPARTURE_RUNNING)
				.getResultList();
		List<Departure> mine = new ArrayList<Departure>();
		for (Departure d : running) {
			if (bookingService.hasConfirmedBooking(customerId,
					d.getDepartureId())) {
				mine.add(d);
			}
		}
		return mine;
	}
}
