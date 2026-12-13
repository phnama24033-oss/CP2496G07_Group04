//--------------------------- MAIN ---------------------------//
//  Filename	:	PlaceServiceImpl.java
//  Purpose		:	Cai dat PlaceService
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

import com.antravel.entity.DmPlace;
import jakarta.ejb.Stateless;
import java.util.List;

/**
 * Cài đặt PlaceService. Người phụ trách module catalog viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class PlaceServiceImpl extends AbstractCatalogImpl<DmPlace>
		implements PlaceService {

	// Methods ---------------------------------------------------

	@Override
	protected Class<DmPlace> getEntityClass() {
		return DmPlace.class;
	}

	@Override
	protected String getIdName() {
		return "placeId";
	}

	@Override
	public List<DmPlace> findByType(String placeType, boolean includeHidden) {
		// Implementation go here
		throw notImplemented();
	}
}
