//--------------------------- MAIN ---------------------------//
//  Filename	:	TaxController.java
//  Purpose		:	Backing bean cua thuế suất, hóa đơn, kê khai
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
import com.antravel.finance.service.TaxService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Thuế suất, hóa đơn, kê khai.
 * @author Project Team
 */
@Named
@ViewScoped
public class TaxController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private TaxService taxService;


	// Constructors -------------------------------------------------

	public TaxController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
