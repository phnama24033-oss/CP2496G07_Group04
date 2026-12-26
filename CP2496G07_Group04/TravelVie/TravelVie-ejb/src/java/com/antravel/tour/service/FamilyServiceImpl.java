//--------------------------- MAIN ---------------------------//
//  Filename	:	FamilyServiceImpl.java
//  Purpose		:	Cai dat FamilyService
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
import com.antravel.entity.Booking;
import com.antravel.entity.TourDay;
import com.antravel.entity.TourStop;
import jakarta.ejb.Stateless;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Cài đặt FamilyService. Người phụ trách module tour viết code trong file này.
 * @author Project Team
 */
@Stateless
public class FamilyServiceImpl extends AbstractService
		implements FamilyService {

	// Methods ---------------------------------------------------

	@Override
	public Booking submitRequest(Integer customerId, LocalDate startDate,
			int adultCount, int childCount, String contactName,
			String contactPhone, String contactEmail, List<TourDay> dayList,
			List<TourStop> stopList) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Booking> findRequests(Integer creatorId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void takeRequest(Integer bookingId, Integer creatorId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void adjustItinerary(Integer tourId, List<TourDay> dayList,
			List<TourStop> stopList) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void sendQuote(Integer bookingId, BigDecimal adultPrice,
			BigDecimal childRate) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void confirmRequest(Integer bookingId, Integer creatorId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void rejectRequest(Integer bookingId, Integer creatorId,
			String reason) {
		// Implementation go here
		throw notImplemented();
	}
}
