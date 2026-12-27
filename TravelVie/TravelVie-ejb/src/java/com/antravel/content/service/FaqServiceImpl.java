//--------------------------- MAIN ---------------------------//
//  Filename	:	FaqServiceImpl.java
//  Purpose		:	Cai dat FaqService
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
import com.antravel.entity.Faq;
import jakarta.ejb.Stateless;
import java.util.List;

/**
 * Cài đặt FaqService. Người phụ trách module content viết code trong file này.
 * @author Project Team
 */
@Stateless
public class FaqServiceImpl extends AbstractService
		implements FaqService {

	// Methods ---------------------------------------------------

	@Override
	public List<Faq> findFaqs(boolean activeOnly) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public Faq saveFaq(Faq faq) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void changeActive(Integer faqId, boolean active) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public Faq matchQuestion(String text) {
		// Implementation go here
		throw notImplemented();
	}
}
