//--------------------------- MAIN ---------------------------//
//  Filename	:	PartnerController.java
//  Purpose		:	Backing bean cua danh mục đối tác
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
import com.antravel.catalog.service.PartnerService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Danh mục đối tác.
 * @author Project Team
 */
@Named
@ViewScoped
public class PartnerController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private PartnerService partnerService;


	// Constructors -------------------------------------------------

	public PartnerController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
