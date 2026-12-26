//--------------------------- MAIN ---------------------------//
//  Filename	:	TripAssignment.java
//  Purpose		:	Entity anh xa bang TripAssignment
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
import java.math.BigDecimal;

/**
 * Entity bang TripAssignment. Chi nhom truong du an duoc sua file nay.
 * @author Project Team
 */
@Entity
@Table(name = "TripAssignment")
@IdClass(TripAssignmentPK.class)
public class TripAssignment implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@Id
	@Column(name = "departureId")
	private Integer departureId;

	@Id
	@Column(name = "userId")
	private Integer userId;

	@Column(name = "duty")
	private String duty;

	@Column(name = "commission")
	private BigDecimal commission = BigDecimal.ZERO;


	// Constructors -------------------------------------------------

	public TripAssignment() {
	}


	// Getters and Setters ----------------------------------------

	public Integer getDepartureId() {
		return departureId;
	}

	public void setDepartureId(Integer departureId) {
		this.departureId = departureId;
	}

	public Integer getUserId() {
		return userId;
	}

	public void setUserId(Integer userId) {
		this.userId = userId;
	}

	public String getDuty() {
		return duty;
	}

	public void setDuty(String duty) {
		this.duty = duty;
	}

	public BigDecimal getCommission() {
		return commission;
	}

	public void setCommission(BigDecimal commission) {
		this.commission = commission;
	}
}
