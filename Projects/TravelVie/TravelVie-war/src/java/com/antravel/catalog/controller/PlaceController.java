//--------------------------- MAIN ---------------------------//
//  Filename	:	PlaceController.java
//  Purpose		:	Backing bean cua kho địa điểm: tham quan, khách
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
import com.antravel.catalog.service.PlaceService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Kho địa điểm: tham quan, khách sạn, nhà hàng, nơi tổ chức sự
 * kiện.
 * @author Project Team
 */
@Named
@ViewScoped
public class PlaceController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private PlaceService placeService;


	// Constructors -------------------------------------------------

	public PlaceController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
