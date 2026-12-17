//--------------------------- MAIN ---------------------------//
//  Filename	:	BookingServiceImpl.java
//  Purpose		:	Cai dat BookingService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:	16/12/2026
//  Content		:	Cài findCustomerIds, hasConfirmedBooking cho SOS
//  ChangedSign	:
package com.antravel.booking.service;

import com.antravel.common.AbstractService;
import com.antravel.common.IConstants;
import com.antravel.entity.Booking;
import com.antravel.entity.DmInsurance;
import com.antravel.entity.Passenger;
import jakarta.ejb.Stateless;
import java.math.BigDecimal;
import java.util.List;

/**
 * Cài đặt BookingService. Người phụ trách module booking viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class BookingServiceImpl extends AbstractService
		implements BookingService {

	// Methods ---------------------------------------------------

	@Override
	public Booking createBooking(Integer customerId, Integer createdBy,
			Integer departureId, int adultCount, int childCount,
			String contactName, String contactPhone, String contactEmail,
			Integer insuranceId, List<Passenger> passengerList) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public Booking createRequest(Integer customerId, Integer departureId,
			int adultCount, int childCount, String contactName,
			String contactPhone, String contactEmail) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void applyQuote(Integer bookingId, BigDecimal totalAmount) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void openForPayment(Integer bookingId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void confirmBooking(Integer bookingId, Integer staffId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void rejectBooking(Integer bookingId, Integer staffId,
			String reason) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void changePriority(Integer bookingId, int priority) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void resendRequest(Integer bookingId, Integer customerId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public BigDecimal estimateRefund(Integer bookingId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void cancelBooking(Integer bookingId, Integer userId,
			String reason) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void cancelByDeparture(Integer departureId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public int expireHolds() {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Booking> findByCustomer(Integer customerId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Booking> findByDeparture(Integer departureId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public Booking findBooking(Integer bookingId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Passenger> findPassengers(Integer departureId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Integer> findCustomerIds(Integer departureId) {
		return em.createQuery("SELECT DISTINCT b.customerId FROM Booking b"
				+ " WHERE b.departureId = :id AND b.customerId IS NOT NULL"
				+ " AND b.status = :status", Integer.class)
				.setParameter("id", departureId)
				.setParameter("status", IConstants.BOOKING_CONFIRMED)
				.getResultList();
	}

	@Override
	public boolean hasConfirmedBooking(Integer customerId,
			Integer departureId) {
		return em.createQuery("SELECT COUNT(b) FROM Booking b"
				+ " WHERE b.customerId = :customer AND b.departureId = :id"
				+ " AND b.status = :status", Long.class)
				.setParameter("customer", customerId)
				.setParameter("id", departureId)
				.setParameter("status", IConstants.BOOKING_CONFIRMED)
				.getSingleResult() > 0;
	}

	@Override
	public DmInsurance findInsurance(Integer customerId, Integer departureId) {
		// Implementation go here
		throw notImplemented();
	}
}
