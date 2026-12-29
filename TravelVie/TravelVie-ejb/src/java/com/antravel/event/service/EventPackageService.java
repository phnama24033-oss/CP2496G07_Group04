//  Filename	:	EventPackageService.java
//  Purpose	:	Quan ly goi su kien mau
//  Create date	:	29/12/2026
//  Author	:	Project Team
//  Version	:	1.0
//  Copyright	:	An Travel and Events
//  ChangedSign	:	
package com.antravel.event.service;

import com.antravel.entity.EventPackage;
import jakarta.ejb.Local;
import java.util.List;

/** Quản lý gói sự kiện mẫu. Module: event. */
@Local
public interface EventPackageService {

	List<EventPackage> findAll(Integer actorId);

	EventPackage save(EventPackage input, Integer actorId);

	/** status: PENDING, APPROVED, REJECTED hoặc HIDDEN */
	void changeStatus(Integer packageId, String status, String note,
			Integer actorId);
}
