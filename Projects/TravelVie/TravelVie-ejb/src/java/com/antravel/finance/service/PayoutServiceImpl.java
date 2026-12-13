//--------------------------- MAIN ---------------------------//
//  Filename	:	PayoutServiceImpl.java
//  Purpose		:	Cai dat PayoutService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.finance.service;

import com.antravel.common.AbstractService;
import com.antravel.entity.CashEntry;
import jakarta.ejb.Stateless;
import java.math.BigDecimal;
import java.util.List;

/**
 * Cài đặt PayoutService. Người phụ trách module finance viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class PayoutServiceImpl extends AbstractService
		implements PayoutService {

	// Methods ---------------------------------------------------

	@Override
	public BigDecimal calculateCommission(Integer departureId,
			Integer guideId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public CashEntry payCommission(Integer departureId, Integer guideId,
			Integer accountantId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<CashEntry> findPayments(Integer guideId) {
		// Implementation go here
		throw notImplemented();
	}
}
