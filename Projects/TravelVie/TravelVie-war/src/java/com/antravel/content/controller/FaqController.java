//--------------------------- MAIN ---------------------------//
//  Filename	:	FaqController.java
//  Purpose		:	Backing bean cua câu hỏi thường gặp
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.content.controller;

import com.antravel.common.BaseController;
import com.antravel.content.service.FaqService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Câu hỏi thường gặp.
 * @author Project Team
 */
@Named
@ViewScoped
public class FaqController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private FaqService faqService;


	// Constructors -------------------------------------------------

	public FaqController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
