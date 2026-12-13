//--------------------------- MAIN ---------------------------//
//  Filename	:	AiServiceImpl.java
//  Purpose		:	Cai dat AiService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.event.service;

import com.antravel.common.AbstractService;
import com.antravel.entity.AiSuggestion;
import jakarta.ejb.Stateless;
import java.util.List;

/**
 * Cài đặt AiService. Người phụ trách module event viết code trong file này.
 * @author Project Team
 */
@Stateless
public class AiServiceImpl extends AbstractService
		implements AiService {

	// Methods ---------------------------------------------------

	@Override
	public AiSuggestion suggest(Integer userId, Integer eventId,
			String taskType, String prompt) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void acceptSuggestion(Integer suggestionId, Integer userId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void rejectSuggestion(Integer suggestionId, Integer userId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public List<AiSuggestion> findHistory(Integer eventId) {
		// Implementation go here
		throw notImplemented();
	}
}
