//--------------------------- MAIN ---------------------------//
//  Filename	:	AuditController.java
//  Purpose		:	Backing bean cua nhật ký thay đổi dữ liệu
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.account.controller;

import com.antravel.common.BaseController;
import com.antravel.account.service.AuditService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Nhật ký thay đổi dữ liệu.
 * @author Project Team
 */
@Named
@ViewScoped
public class AuditController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private AuditService auditService;


	// Constructors -------------------------------------------------

	public AuditController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
