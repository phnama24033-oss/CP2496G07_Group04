//--------------------------- MAIN ---------------------------//
//  Filename	:	CommentController.java
//  Purpose		:	Backing bean cua bình luận, chấm sao, hỏi đáp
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
import com.antravel.content.service.CommentService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Bình luận, chấm sao, hỏi đáp dưới bài.
 * @author Project Team
 */
@Named
@ViewScoped
public class CommentController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private CommentService commentService;


	// Constructors -------------------------------------------------

	public CommentController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
