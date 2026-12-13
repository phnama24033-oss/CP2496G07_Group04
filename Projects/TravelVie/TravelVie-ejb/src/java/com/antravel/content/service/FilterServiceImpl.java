//--------------------------- MAIN ---------------------------//
//  Filename	:	FilterServiceImpl.java
//  Purpose		:	Cai dat FilterService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.content.service;

import com.antravel.common.AbstractService;
import com.antravel.entity.BannedWord;
import jakarta.ejb.Stateless;
import java.util.List;

/**
 * Cài đặt FilterService. Người phụ trách module content viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class FilterServiceImpl extends AbstractService
		implements FilterService {

	// Methods ---------------------------------------------------

	@Override
	public List<BannedWord> findWords() {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public BannedWord addWord(String word) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void removeWord(String word) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public boolean containsBanned(String text) {
		// Implementation go here
		throw notImplemented();
	}
}
