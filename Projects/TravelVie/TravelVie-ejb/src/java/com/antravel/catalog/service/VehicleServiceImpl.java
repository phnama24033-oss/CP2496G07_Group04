//--------------------------- MAIN ---------------------------//
//  Filename	:	VehicleServiceImpl.java
//  Purpose		:	Cai dat VehicleService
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

import com.antravel.entity.DmVehicle;
import jakarta.ejb.Stateless;
import java.util.List;

/**
 * Cài đặt VehicleService. Người phụ trách module catalog viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class VehicleServiceImpl extends AbstractCatalogImpl<DmVehicle>
		implements VehicleService {

	// Methods ---------------------------------------------------

	@Override
	protected Class<DmVehicle> getEntityClass() {
		return DmVehicle.class;
	}

	@Override
	protected String getIdName() {
		return "vehicleId";
	}

	@Override
	public boolean existsPlate(String plateNumber) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<DmVehicle> findUsable() {
		// Implementation go here
		throw notImplemented();
	}
}
