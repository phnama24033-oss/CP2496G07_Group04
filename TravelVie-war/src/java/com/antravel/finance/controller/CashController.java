//--------------------------- MAIN ---------------------------//
//  Filename	:	CashController.java
//  Purpose		:	Backing bean cua thanh toán, hoàn tiền, sổ thu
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
import com.antravel.finance.service.CashService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Thanh toán, hoàn tiền, sổ thu chi.
 * @author Project Team
 */
@Named
@ViewScoped
public class CashController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private CashService cashService;


	// Constructors -------------------------------------------------

	public CashController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
