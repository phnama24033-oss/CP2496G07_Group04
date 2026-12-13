//--------------------------- MAIN ---------------------------//
//  Filename	:	TourServiceImpl.java
//  Purpose		:	Cai dat TourService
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
import com.antravel.entity.CancelPolicy;
import com.antravel.entity.Tour;
import com.antravel.entity.TourDay;
import com.antravel.entity.TourStop;
import jakarta.ejb.Stateless;
import java.math.BigDecimal;
import java.util.List;

/**
 * Cài đặt TourService. Người phụ trách module tour viết code trong file này.
 * @author Project Team
 */
@Stateless
public class TourServiceImpl extends AbstractService
		implements TourService {

	// Methods ---------------------------------------------------

	@Override
	public Tour saveTour(Tour tour, List<TourDay> dayList,
			List<TourStop> stopList, List<CancelPolicy> policyList) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void submitTour(Integer tourId, Integer creatorId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void reviewTour(Integer tourId, Integer adminId, boolean approved,
			String reason) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void suspendTour(Integer tourId, Integer adminId, String reason) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void requestChange(Integer tourId, Integer creatorId,
			String action) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void decideChange(Integer tourId, Integer adminId,
			boolean approved) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Tour> findTours(String tourType, Integer categoryId,
			String province, BigDecimal maxPrice, String keyword) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Tour> findToursOf(Integer creatorId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public Tour findTour(Integer tourId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<TourDay> findDays(Integer tourId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<TourStop> findStops(Integer tourId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<CancelPolicy> findPolicies(Integer tourId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public CancelPolicy savePolicy(CancelPolicy policy) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void deletePolicy(Integer policyId) {
		// Implementation go here
		throw notImplemented();
	}
}
