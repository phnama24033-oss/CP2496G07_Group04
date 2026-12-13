//--------------------------- MAIN ---------------------------//
//  Filename	:	DocumentController.java
//  Purpose		:	Backing bean cua hợp đồng, hóa đơn điện tử, gửi
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.document.controller;

import com.antravel.common.BaseController;
import com.antravel.document.service.DocumentService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Hợp đồng, hóa đơn điện tử, gửi email.
 * @author Project Team
 */
@Named
@ViewScoped
public class DocumentController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private DocumentService documentService;


	// Constructors -------------------------------------------------

	public DocumentController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
