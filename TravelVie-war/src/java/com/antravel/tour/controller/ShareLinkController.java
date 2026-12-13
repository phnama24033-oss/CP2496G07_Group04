//--------------------------- MAIN ---------------------------//
//  Filename	:	ShareLinkController.java
//  Purpose		:	Backing bean cua link theo dõi chuyến cho người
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
import com.antravel.tour.service.ShareLinkService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Link theo dõi chuyến cho người thân.
 * @author Project Team
 */
@Named
@ViewScoped
public class ShareLinkController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private ShareLinkService shareLinkService;


	// Constructors -------------------------------------------------

	public ShareLinkController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
