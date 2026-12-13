//--------------------------- MAIN ---------------------------//
//  Filename	:	EventController.java
//  Purpose		:	Backing bean cua quy trình tổ chức sự kiện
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
import com.antravel.event.service.EventService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Quy trình tổ chức sự kiện.
 * @author Project Team
 */
@Named
@ViewScoped
public class EventController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private EventService eventService;


	// Constructors -------------------------------------------------

	public EventController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
