//--------------------------- MAIN ---------------------------//
//  Filename	:	ReportController.java
//  Purpose		:	Backing bean cua báo cáo tài chính và đặt tour
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.finance.controller;

import com.antravel.common.BaseController;
import com.antravel.finance.service.ReportService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Báo cáo tài chính và đặt tour.
 * @author Project Team
 */
@Named
@ViewScoped
public class ReportController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private ReportService reportService;


	// Constructors -------------------------------------------------

	public ReportController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
