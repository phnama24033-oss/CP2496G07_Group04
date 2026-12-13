//--------------------------- MAIN ---------------------------//
//  Filename	:	PartnerServiceImpl.java
//  Purpose		:	Cai dat PartnerService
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

import com.antravel.entity.DmPartner;
import jakarta.ejb.Stateless;

/**
 * Cài đặt PartnerService. Người phụ trách module catalog viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class PartnerServiceImpl extends AbstractCatalogImpl<DmPartner>
		implements PartnerService {

	// Methods ---------------------------------------------------

	@Override
	protected Class<DmPartner> getEntityClass() {
		return DmPartner.class;
	}

	@Override
	protected String getIdName() {
		return "partnerId";
	}


}
