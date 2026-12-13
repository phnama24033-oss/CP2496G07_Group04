//--------------------------- MAIN ---------------------------//
//  Filename	:	InsuranceServiceImpl.java
//  Purpose		:	Cai dat InsuranceService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.catalog.service;

import com.antravel.entity.DmInsurance;
import jakarta.ejb.Stateless;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Cài đặt InsuranceService. Người phụ trách module catalog viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class InsuranceServiceImpl extends AbstractCatalogImpl<DmInsurance>
		implements InsuranceService {

	// Methods ---------------------------------------------------

	@Override
	protected Class<DmInsurance> getEntityClass() {
		return DmInsurance.class;
	}

	@Override
	protected String getIdName() {
		return "insuranceId";
	}

	@Override
	public List<DmInsurance> findValid(LocalDate onDate) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public BigDecimal calculateFee(Integer insuranceId, int personCount,
			int dayCount) {
		// Implementation go here
		throw notImplemented();
	}
}
