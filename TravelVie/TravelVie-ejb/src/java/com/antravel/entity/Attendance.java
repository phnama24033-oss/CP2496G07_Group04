//--------------------------- MAIN ---------------------------//
//  Filename	:	Attendance.java
//  Purpose		:	Entity anh xa bang Attendance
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
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Entity bang Attendance. Chi nhom truong du an duoc sua file nay.
 * @author Project Team
 */
@Entity
@Table(name = "Attendance")
@IdClass(AttendancePK.class)
public class Attendance implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@Id
	@Column(name = "passengerId")
	private Integer passengerId;

	@Id
	@Column(name = "stopId")
	private Integer stopId;

	@Column(name = "isPresent")
	private Boolean isPresent;

	@Column(name = "checkedAt")
	private LocalDateTime checkedAt = LocalDateTime.now();


	// Constructors -------------------------------------------------

	public Attendance() {
	}


	// Getters and Setters ----------------------------------------

	public Integer getPassengerId() {
		return passengerId;
	}

	public void setPassengerId(Integer passengerId) {
		this.passengerId = passengerId;
	}

	public Integer getStopId() {
		return stopId;
	}

	public void setStopId(Integer stopId) {
		this.stopId = stopId;
	}

	public Boolean getIsPresent() {
		return isPresent;
	}

	public void setIsPresent(Boolean isPresent) {
		this.isPresent = isPresent;
	}

	public LocalDateTime getCheckedAt() {
		return checkedAt;
	}

	public void setCheckedAt(LocalDateTime checkedAt) {
		this.checkedAt = checkedAt;
	}
}
