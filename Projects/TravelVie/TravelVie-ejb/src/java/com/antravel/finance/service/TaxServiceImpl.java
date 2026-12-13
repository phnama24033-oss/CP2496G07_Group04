//--------------------------- MAIN ---------------------------//
//  Filename	:	TaxServiceImpl.java
//  Purpose		:	Cai dat TaxService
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
import com.antravel.entity.TaxDeclaration;
import com.antravel.entity.TaxRate;
import jakarta.ejb.Stateless;
import java.time.LocalDate;
import java.util.List;

/**
 * Cài đặt TaxService. Người phụ trách module finance viết code trong file này.
 * @author Project Team
 */
@Stateless
public class TaxServiceImpl extends AbstractService
		implements TaxService {

	// Methods ---------------------------------------------------

	@Override
	public List<TaxRate> findRates() {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public TaxRate saveRate(TaxRate rate) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public TaxDeclaration buildDeclaration(LocalDate periodMonth,
			Integer accountantId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void fileDeclaration(Integer declarationId, Integer accountantId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<TaxDeclaration> findDeclarations() {
		// Implementation go here
		throw notImplemented();
	}
}
