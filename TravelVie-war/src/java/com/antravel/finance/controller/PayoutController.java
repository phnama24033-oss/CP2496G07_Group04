//--------------------------- MAIN ---------------------------//
//  Filename	:	PayoutController.java
//  Purpose		:	Backing bean cua hoa hồng hướng dẫn viên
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
import com.antravel.finance.service.PayoutService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Hoa hồng hướng dẫn viên.
 * @author Project Team
 */
@Named
@ViewScoped
public class PayoutController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private PayoutService payoutService;


	// Constructors -------------------------------------------------

	public PayoutController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
