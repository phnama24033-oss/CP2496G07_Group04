//--------------------------- MAIN ---------------------------//
//  Filename	:	CashServiceImpl.java
//  Purpose		:	Cai dat CashService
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
import java.time.LocalDateTime;
import java.util.List;

/**
 * Cài đặt CashService. Người phụ trách module finance viết code trong file này.
 * @author Project Team
 */
@Stateless
public class CashServiceImpl extends AbstractService
		implements CashService {

	// Methods ---------------------------------------------------

	@Override
	public CashEntry recordPayment(Integer bookingId, BigDecimal amount,
			String payMethod, String referenceCode, Integer userId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void confirmPayment(Integer entryId, Integer accountantId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void markFailed(Integer entryId, Integer accountantId, String note) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void reconcile(Integer entryId, Integer accountantId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public CashEntry refund(Integer bookingId, BigDecimal amount,
			Integer accountantId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public CashEntry recordEntry(CashEntry entry) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<CashEntry> findEntries(String entryType, LocalDateTime fromTime,
			LocalDateTime toTime) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<CashEntry> findByBooking(Integer bookingId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<CashEntry> findPending() {
		// Implementation go here
		throw notImplemented();
	}
}
