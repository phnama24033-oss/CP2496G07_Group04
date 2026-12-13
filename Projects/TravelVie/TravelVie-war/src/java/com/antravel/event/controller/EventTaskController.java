//--------------------------- MAIN ---------------------------//
//  Filename	:	EventTaskController.java
//  Purpose		:	Backing bean cua timeline, phân công, tiến độ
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
import com.antravel.event.service.EventTaskService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Timeline, phân công, tiến độ sự kiện.
 * @author Project Team
 */
@Named
@ViewScoped
public class EventTaskController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private EventTaskService eventTaskService;


	// Constructors -------------------------------------------------

	public EventTaskController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
