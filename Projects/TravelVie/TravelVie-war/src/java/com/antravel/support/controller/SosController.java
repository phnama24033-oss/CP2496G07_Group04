//--------------------------- MAIN ---------------------------//
//  Filename	:	SosController.java
//  Purpose		:	Backing bean cua cảnh báo khẩn cấp sos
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
import com.antravel.support.service.SosService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Cảnh báo khẩn cấp SOS.
 * @author Project Team
 */
@Named
@ViewScoped
public class SosController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private SosService sosService;


	// Constructors -------------------------------------------------

	public SosController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
