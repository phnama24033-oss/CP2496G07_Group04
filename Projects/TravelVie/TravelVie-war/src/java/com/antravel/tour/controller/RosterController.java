//--------------------------- MAIN ---------------------------//
//  Filename	:	RosterController.java
//  Purpose		:	Backing bean cua phân công hướng dẫn viên và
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
import com.antravel.tour.service.RosterService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Phân công hướng dẫn viên và nhân viên.
 * @author Project Team
 */
@Named
@ViewScoped
public class RosterController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private RosterService rosterService;


	// Constructors -------------------------------------------------

	public RosterController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
