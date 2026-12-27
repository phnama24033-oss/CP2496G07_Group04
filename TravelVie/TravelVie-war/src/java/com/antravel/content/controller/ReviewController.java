//--------------------------- MAIN ---------------------------//
//  Filename	:	ReviewController.java
//  Purpose		:	Backing bean cua đánh giá dịch vụ sau tour
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.content.controller;

import com.antravel.common.BaseController;
import com.antravel.content.service.ReviewService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Đánh giá dịch vụ sau tour.
 * @author Project Team
 */
@Named
@ViewScoped
public class ReviewController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private ReviewService reviewService;


	// Constructors -------------------------------------------------

	public ReviewController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
