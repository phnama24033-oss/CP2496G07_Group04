//--------------------------- MAIN ---------------------------//
//  Filename	:	ReviewServiceImpl.java
//  Purpose		:	Cai dat ReviewService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.content.service;

import com.antravel.common.AbstractService;
import com.antravel.entity.TourReview;
import jakarta.ejb.Stateless;
import java.util.List;

/**
 * Cài đặt ReviewService. Người phụ trách module content viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class ReviewServiceImpl extends AbstractService
		implements ReviewService {

	// Methods ---------------------------------------------------

	@Override
	public TourReview submitReview(TourReview review, Integer customerId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void remindReviews(Integer departureId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<TourReview> findByCreator(Integer creatorId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<TourReview> findByGuide(Integer guideId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void replyReview(Integer bookingId, Integer creatorId,
			String reply) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void moderateReview(Integer bookingId, Integer creatorId,
			String status) {
		// Implementation go here
		throw notImplemented();
	}
}
