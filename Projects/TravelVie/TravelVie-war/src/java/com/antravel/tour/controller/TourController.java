//--------------------------- MAIN ---------------------------//
//  Filename	:	TourController.java
//  Purpose		:	Backing bean cua quản lý tour, duyệt tour,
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
import com.antravel.tour.service.TourService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Quản lý tour, duyệt tour, chính sách hủy.
 * @author Project Team
 */
@Named
@ViewScoped
public class TourController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private TourService tourService;


	// Constructors -------------------------------------------------

	public TourController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
