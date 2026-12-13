//--------------------------- MAIN ---------------------------//
//  Filename	:	EventCostServiceImpl.java
//  Purpose		:	Cai dat EventCostService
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
import com.antravel.entity.EventCost;
import jakarta.ejb.Stateless;
import java.math.BigDecimal;
import java.util.List;

/**
 * Cài đặt EventCostService. Người phụ trách module event viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class EventCostServiceImpl extends AbstractService
		implements EventCostService {

	// Methods ---------------------------------------------------

	@Override
	public EventCost addQuote(EventCost cost) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<EventCost> findCosts(Integer eventId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void chooseQuote(Integer costId, boolean selected) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public BigDecimal estimateBudget(Integer eventId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void confirmWithPartner(Integer costId) {
		// Implementation go here
		throw notImplemented();
	}
}
