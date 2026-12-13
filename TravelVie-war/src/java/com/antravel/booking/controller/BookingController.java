//--------------------------- MAIN ---------------------------//
//  Filename	:	BookingController.java
//  Purpose		:	Backing bean cua đặt tour, xác nhận, hủy, giữ
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.booking.controller;

import com.antravel.common.BaseController;
import com.antravel.booking.service.BookingService;
import jakarta.ejb.EJB;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import java.io.Serializable;

/**
 * Backing bean: Đặt tour, xác nhận, hủy, giữ chỗ.
 * @author Project Team
 */
@Named
@ViewScoped
public class BookingController extends BaseController
		implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@EJB
	private BookingService bookingService;


	// Constructors -------------------------------------------------

	public BookingController() {
		// Implementation go here
	}


	// Listeners -------------------------------------------------


	// Methods ---------------------------------------------------


	// Getters and Setters ----------------------------------------

}
