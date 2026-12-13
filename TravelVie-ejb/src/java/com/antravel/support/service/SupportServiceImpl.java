//--------------------------- MAIN ---------------------------//
//  Filename	:	SupportServiceImpl.java
//  Purpose		:	Cai dat SupportService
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
import com.antravel.entity.SupportMessage;
import com.antravel.entity.SupportRequest;
import jakarta.ejb.Stateless;
import java.util.List;

/**
 * Cài đặt SupportService. Người phụ trách module support viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class SupportServiceImpl extends AbstractService
		implements SupportService {

	// Methods ---------------------------------------------------

	@Override
	public SupportRequest openChat(Integer customerId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public SupportMessage sendMessage(Integer requestId, Integer senderId,
			String content) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<SupportMessage> findMessages(Integer requestId, Integer userId,
			int limit) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<SupportRequest> findRequests(Integer staffId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void takeRequest(Integer requestId, Integer staffId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void closeRequest(Integer requestId, Integer staffId) {
		// Implementation go here
		throw notImplemented();
	}
}
