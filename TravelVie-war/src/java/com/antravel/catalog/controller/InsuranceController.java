//--------------------------- MAIN ---------------------------//
//  Filename	:	InsuranceController.java
//  Purpose		:	Backing bean cua danh mục bảo hiểm du lịch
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
import com.antravel.catalog.service.InsuranceService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Danh mục bảo hiểm du lịch.
 * @author Project Team
 */
@Named
@ViewScoped
public class InsuranceController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private InsuranceService insuranceService;


	// Constructors -------------------------------------------------

	public InsuranceController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
