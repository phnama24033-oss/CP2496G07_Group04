//--------------------------- MAIN ---------------------------//
//  Filename	:	Passenger.java
//  Purpose		:	Entity anh xa bang Passenger
//  Create date	:	08/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * Entity bang Passenger. Chi nhom truong du an duoc sua file nay.
 * @author Project Team
 */
@Entity
@Table(name = "Passenger")
public class Passenger implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "passengerId")
	private Integer passengerId;

	@Column(name = "bookingId")
	private Integer bookingId;

	@Column(name = "fullName")
	private String fullName;

	@Column(name = "birthDate")
	private LocalDate birthDate;

	@Column(name = "phone")
	private String phone;


	// Constructors -------------------------------------------------

	public Passenger() {
	}


	// Getters and Setters ----------------------------------------

	public Integer getPassengerId() {
		return passengerId;
	}

	public void setPassengerId(Integer passengerId) {
		this.passengerId = passengerId;
	}

	public Integer getBookingId() {
		return bookingId;
	}

	public void setBookingId(Integer bookingId) {
		this.bookingId = bookingId;
	}

	public String getFullName() {
		return fullName;
	}

	public void setFullName(String fullName) {
		this.fullName = fullName;
	}

	public LocalDate getBirthDate() {
		return birthDate;
	}

	public void setBirthDate(LocalDate birthDate) {
		this.birthDate = birthDate;
	}

	public String getPhone() {
		return phone;
	}

	public void setPhone(String phone) {
		this.phone = phone;
	}
}
