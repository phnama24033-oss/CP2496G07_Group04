//--------------------------- MAIN ---------------------------//
//  Filename	:	DepartureController.java
//  Purpose		:	Backing bean cua chuyến khởi hành
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.controller;

import com.antravel.common.BaseController;
import com.antravel.tour.service.DepartureService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Chuyến khởi hành.
 * @author Project Team
 */
@Named
@ViewScoped
public class DepartureController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private DepartureService departureService;


	// Constructors -------------------------------------------------

	public DepartureController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
