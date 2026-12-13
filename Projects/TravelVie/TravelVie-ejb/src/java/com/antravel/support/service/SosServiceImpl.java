//--------------------------- MAIN ---------------------------//
//  Filename	:	SosServiceImpl.java
//  Purpose		:	Cai dat SosService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.support.service;

import com.antravel.common.AbstractService;
import com.antravel.entity.SosAlert;
import jakarta.ejb.Stateless;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Cài đặt SosService. Người phụ trách module support viết code trong file này.
 * @author Project Team
 */
@Stateless
public class SosServiceImpl extends AbstractService
		implements SosService {

	// Methods ---------------------------------------------------

	@Override
	public SosAlert sendAlert(Integer customerId, Integer departureId,
			String message, BigDecimal latitude, BigDecimal longitude) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<SosAlert> findOpenAlerts(Integer staffId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<SosAlert> findAlertsOfCustomer(Integer customerId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void acceptAlert(Integer staffId, Integer sosId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void resolveAlert(Integer operatorId, Integer sosId,
			String resultNote) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void sendEmergencyNotice(Integer guideId, Integer departureId,
			String content) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<SosAlert> findAlerts(LocalDateTime fromTime,
			LocalDateTime toTime) {
		// Implementation go here
		throw notImplemented();
	}
}
