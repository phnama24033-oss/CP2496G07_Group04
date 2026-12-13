//--------------------------- MAIN ---------------------------//
//  Filename	:	NoticeController.java
//  Purpose		:	Backing bean cua thông báo trong trang và thông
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
import com.antravel.support.service.NoticeService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Thông báo trong trang và thông báo đẩy.
 * @author Project Team
 */
@Named
@ViewScoped
public class NoticeController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private NoticeService noticeService;


	// Constructors -------------------------------------------------

	public NoticeController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
