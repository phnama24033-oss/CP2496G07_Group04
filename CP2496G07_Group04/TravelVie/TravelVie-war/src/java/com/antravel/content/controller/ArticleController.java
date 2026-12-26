//--------------------------- MAIN ---------------------------//
//  Filename	:	ArticleController.java
//  Purpose		:	Backing bean cua bài viết cẩm nang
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
import com.antravel.content.service.ArticleService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Bài viết cẩm nang.
 * @author Project Team
 */
@Named
@ViewScoped
public class ArticleController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private ArticleService articleService;


	// Constructors -------------------------------------------------

	public ArticleController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
