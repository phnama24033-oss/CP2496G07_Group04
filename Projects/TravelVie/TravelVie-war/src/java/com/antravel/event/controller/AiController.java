//--------------------------- MAIN ---------------------------//
//  Filename	:	AiController.java
//  Purpose		:	Backing bean cua ai hỗ trợ lập kế hoạch sự kiện
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.event.controller;

import com.antravel.common.BaseController;
import com.antravel.event.service.AiService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: AI hỗ trợ lập kế hoạch sự kiện (Gemini).
 * @author Project Team
 */
@Named
@ViewScoped
public class AiController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private AiService aiService;


	// Constructors -------------------------------------------------

	public AiController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
