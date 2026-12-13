//--------------------------- MAIN ---------------------------//
//  Filename	:	StopCheckin.java
//  Purpose		:	Entity anh xa bang StopCheckin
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
import java.time.LocalDateTime;

/**
 * Entity bang StopCheckin. Chi nhom truong du an duoc sua file nay.
 * @author Project Team
 */
@Entity
@Table(name = "StopCheckin")
@IdClass(StopCheckinPK.class)
public class StopCheckin implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@Id
	@Column(name = "departureId")
	private Integer departureId;

	@Id
	@Column(name = "stopId")
	private Integer stopId;

	@Column(name = "checkedAt")
	private LocalDateTime checkedAt = LocalDateTime.now();

	@Column(name = "latitude")
	private BigDecimal latitude;

	@Column(name = "longitude")
	private BigDecimal longitude;

	@Column(name = "delayMinutes")
	private Integer delayMinutes = 0;

	@Column(name = "note")
	private String note;


	// Constructors -------------------------------------------------

	public StopCheckin() {
	}


	// Getters and Setters ----------------------------------------

	public Integer getDepartureId() {
		return departureId;
	}

	public void setDepartureId(Integer departureId) {
		this.departureId = departureId;
	}

	public Integer getStopId() {
		return stopId;
	}

	public void setStopId(Integer stopId) {
		this.stopId = stopId;
	}

	public LocalDateTime getCheckedAt() {
		return checkedAt;
	}

	public void setCheckedAt(LocalDateTime checkedAt) {
		this.checkedAt = checkedAt;
	}

	public BigDecimal getLatitude() {
		return latitude;
	}

	public void setLatitude(BigDecimal latitude) {
		this.latitude = latitude;
	}

	public BigDecimal getLongitude() {
		return longitude;
	}

	public void setLongitude(BigDecimal longitude) {
		this.longitude = longitude;
	}

	public Integer getDelayMinutes() {
		return delayMinutes;
	}

	public void setDelayMinutes(Integer delayMinutes) {
		this.delayMinutes = delayMinutes;
	}

	public String getNote() {
		return note;
	}

	public void setNote(String note) {
		this.note = note;
	}
}
