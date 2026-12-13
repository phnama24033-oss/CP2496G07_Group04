//--------------------------- MAIN ---------------------------//
//  Filename	:	TemplateController.java
//  Purpose		:	Backing bean cua biểu mẫu hợp đồng và email
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.document.controller;

import com.antravel.common.BaseController;
import com.antravel.document.service.TemplateService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Biểu mẫu hợp đồng và email.
 * @author Project Team
 */
@Named
@ViewScoped
public class TemplateController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private TemplateService templateService;


	// Constructors -------------------------------------------------

	public TemplateController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
