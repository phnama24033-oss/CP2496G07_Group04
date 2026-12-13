//--------------------------- MAIN ---------------------------//
//  Filename	:	VehicleController.java
//  Purpose		:	Backing bean cua danh mục phương tiện
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.catalog.controller;

import com.antravel.common.BaseController;
import com.antravel.catalog.service.VehicleService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Danh mục phương tiện.
 * @author Project Team
 */
@Named
@ViewScoped
public class VehicleController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private VehicleService vehicleService;


	// Constructors -------------------------------------------------

	public VehicleController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
