//--------------------------- MAIN ---------------------------//
//  Filename	:	SupportController.java
//  Purpose		:	Backing bean cua chat với nhân viên điều hành
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.support.controller;

import com.antravel.common.BaseController;
import com.antravel.support.service.SupportService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Chat với nhân viên điều hành.
 * @author Project Team
 */
@Named
@ViewScoped
public class SupportController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private SupportService supportService;


	// Constructors -------------------------------------------------

	public SupportController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
