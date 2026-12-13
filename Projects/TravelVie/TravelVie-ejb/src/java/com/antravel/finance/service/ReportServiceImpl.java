//--------------------------- MAIN ---------------------------//
//  Filename	:	ReportServiceImpl.java
//  Purpose		:	Cai dat ReportService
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
import jakarta.ejb.Stateless;
import java.time.LocalDate;
import java.util.List;

/**
 * Cài đặt ReportService. Người phụ trách module finance viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class ReportServiceImpl extends AbstractService
		implements ReportService {

	// Methods ---------------------------------------------------

	@Override
	public List<Object[]> findRevenueReport(LocalDate fromDate,
			LocalDate toDate) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Object[]> findBookingReport(LocalDate fromDate,
			LocalDate toDate, Integer tourId, Integer categoryId,
			Integer guideId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Object[]> findPendingBookings() {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Object[]> findFinanceReport(LocalDate fromDate,
			LocalDate toDate) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Object[]> findCreatorRevenue(Integer creatorId,
			LocalDate fromDate, LocalDate toDate) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Object[]> findInsuranceRevenue(LocalDate fromDate,
			LocalDate toDate) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public byte[] exportReport(String reportName, LocalDate fromDate,
			LocalDate toDate) {
		// Implementation go here
		throw notImplemented();
	}
}
