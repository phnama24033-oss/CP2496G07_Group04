//--------------------------- MAIN ---------------------------//
//  Filename	:	DebtServiceImpl.java
//  Purpose		:	Cai dat DebtService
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
import com.antravel.entity.PartnerDebt;
import jakarta.ejb.Stateless;
import java.math.BigDecimal;
import java.util.List;

/**
 * Cài đặt DebtService. Người phụ trách module finance viết code trong file này.
 * @author Project Team
 */
@Stateless
public class DebtServiceImpl extends AbstractService
		implements DebtService {

	// Methods ---------------------------------------------------

	@Override
	public PartnerDebt createDebt(PartnerDebt debt) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public CashEntry payDebt(Integer debtId, BigDecimal amount,
			String payMethod, Integer accountantId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Object[]> findDebts(Integer partnerId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<Object[]> findOverdueDebts() {
		// Implementation go here
		throw notImplemented();
	}
}
