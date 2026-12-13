//--------------------------- MAIN ---------------------------//
//  Filename	:	EventCostController.java
//  Purpose		:	Backing bean cua báo giá đối tác và dự toán chi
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
import com.antravel.event.service.EventCostService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Báo giá đối tác và dự toán chi phí.
 * @author Project Team
 */
@Named
@ViewScoped
public class EventCostController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private EventCostService eventCostService;


	// Constructors -------------------------------------------------

	public EventCostController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
