//--------------------------- MAIN ---------------------------//
//  Filename	:	FilterController.java
//  Purpose		:	Backing bean cua bộ lọc từ khóa cấm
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
import com.antravel.content.service.FilterService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Bộ lọc từ khóa cấm.
 * @author Project Team
 */
@Named
@ViewScoped
public class FilterController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private FilterService filterService;


	// Constructors -------------------------------------------------

	public FilterController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
