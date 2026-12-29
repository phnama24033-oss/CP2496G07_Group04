//--------------------------- MAIN ---------------------------//
//  Filename	:	TourStop.java
//  Purpose		:	Entity anh xa bang TourStop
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
import java.time.LocalTime;

/**
 * Entity bang TourStop. Chi nhom truong du an duoc sua file nay.
 * @author Project Team
 */
@Entity
@Table(name = "TourStop")
public class TourStop implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "stopId")
	private Integer stopId;

	@Column(name = "tourId")
	private Integer tourId;

	@Column(name = "dayNumber")
	private Integer dayNumber;

	@Column(name = "placeId")
	private Integer placeId;

	@Column(name = "stopOrder")
	private Integer stopOrder;

	@Column(name = "plannedTime")
	private LocalTime plannedTime;

	@Column(name = "activity")
	private String activity;


	// Constructors -------------------------------------------------

	public TourStop() {
	}


	// Getters and Setters ----------------------------------------

	public Integer getStopId() {
		return stopId;
	}

	public void setStopId(Integer stopId) {
		this.stopId = stopId;
	}

	public Integer getTourId() {
		return tourId;
	}

	public void setTourId(Integer tourId) {
		this.tourId = tourId;
	}

	public Integer getDayNumber() {
		return dayNumber;
	}

	public void setDayNumber(Integer dayNumber) {
		this.dayNumber = dayNumber;
	}

	public Integer getPlaceId() {
		return placeId;
	}

	public void setPlaceId(Integer placeId) {
		this.placeId = placeId;
	}

	public Integer getStopOrder() {
		return stopOrder;
	}

	public void setStopOrder(Integer stopOrder) {
		this.stopOrder = stopOrder;
	}

	public LocalTime getPlannedTime() {
		return plannedTime;
	}

	public void setPlannedTime(LocalTime plannedTime) {
		this.plannedTime = plannedTime;
	}

	public String getActivity() {
		return activity;
	}

	public void setActivity(String activity) {
		this.activity = activity;
	}
}
