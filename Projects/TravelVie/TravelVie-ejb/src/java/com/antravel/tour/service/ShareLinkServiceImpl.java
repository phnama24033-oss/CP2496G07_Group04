//--------------------------- MAIN ---------------------------//
//  Filename	:	ShareLinkServiceImpl.java
//  Purpose		:	Cai dat ShareLinkService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.service;

import com.antravel.common.AbstractService;
import com.antravel.entity.Departure;
import com.antravel.entity.ShareLink;
import jakarta.ejb.Stateless;
import java.util.List;

/**
 * Cài đặt ShareLinkService. Người phụ trách module tour viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class ShareLinkServiceImpl extends AbstractService
		implements ShareLinkService {

	// Methods ---------------------------------------------------

	@Override
	public ShareLink createLink(Integer customerId, Integer departureId,
			String recipientLabel, int validHours) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<ShareLink> findLinks(Integer customerId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void revokeLink(Integer customerId, Integer linkId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public Departure findByCode(String secretCode) {
		// Implementation go here
		throw notImplemented();
	}
}
