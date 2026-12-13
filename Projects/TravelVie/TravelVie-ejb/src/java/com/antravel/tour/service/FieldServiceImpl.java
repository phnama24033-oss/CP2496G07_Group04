//--------------------------- MAIN ---------------------------//
//  Filename	:	FieldServiceImpl.java
//  Purpose		:	Cai dat FieldService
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
import com.antravel.entity.StopCheckin;
import com.antravel.entity.TripLocation;
import jakarta.ejb.Stateless;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Cài đặt FieldService. Người phụ trách module tour viết code trong file này.
 * @author Project Team
 */
@Stateless
public class FieldServiceImpl extends AbstractService
		implements FieldService {

	// Methods ---------------------------------------------------

	@Override
	public void startTour(Integer departureId, Integer guideId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void recordLocation(Integer departureId, Integer guideId,
			BigDecimal latitude, BigDecimal longitude) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public StopCheckin checkIn(Integer departureId, Integer stopId,
			Integer guideId, BigDecimal latitude, BigDecimal longitude,
			String note) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void reportChange(Integer departureId, Integer guideId,
			String noticeType, String content) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void markAttendance(Integer passengerId, Integer stopId,
			boolean present) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void finishTour(Integer departureId, Integer guideId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<StopCheckin> findCheckins(Integer departureId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<TripLocation> findTrack(Integer departureId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Departure> findRunning(Integer creatorId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Object[]> findDelayReport(LocalDateTime fromTime,
			LocalDateTime toTime) {
		// Implementation go here
		throw notImplemented();
	}
}
