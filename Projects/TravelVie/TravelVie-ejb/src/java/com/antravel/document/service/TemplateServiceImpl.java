//--------------------------- MAIN ---------------------------//
//  Filename	:	TemplateServiceImpl.java
//  Purpose		:	Cai dat TemplateService
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.document.service;

import com.antravel.common.AbstractService;
import com.antravel.entity.FormTemplate;
import jakarta.ejb.Stateless;
import java.util.List;

/**
 * Cài đặt TemplateService. Người phụ trách module document viết code trong file
 * này.
 * @author Project Team
 */
@Stateless
public class TemplateServiceImpl extends AbstractService
		implements TemplateService {

	// Methods ---------------------------------------------------

	@Override
	public List<FormTemplate> findTemplates(String templateType) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public FormTemplate saveTemplate(FormTemplate template) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public void changeActive(Integer templateId, boolean active) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public String previewTemplate(Integer templateId) {
		// Implementation go here
		throw notImplemented();
	}

	@Override
	public String fillTemplate(Integer templateId, Integer bookingId) {
		// Implementation go here
		throw notImplemented();
	}
}
