//--------------------------- MAIN ---------------------------//
//  Filename	:	Departure.java
//  Purpose		:	Entity anh xa bang Departure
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
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entity bang Departure. Chi nhom truong du an duoc sua file nay.
 * @author Project Team
 */
@Entity
@Table(name = "Departure")
public class Departure implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "departureId")
	private Integer departureId;

	@Column(name = "tourId")
	private Integer tourId;

	@Column(name = "vehicleId")
	private Integer vehicleId;

	@Column(name = "startAt")
	private LocalDateTime startAt;

	@Column(name = "endAt")
	private LocalDateTime endAt;

	@Column(name = "adultPrice")
	private BigDecimal adultPrice = BigDecimal.ZERO;

	@Column(name = "childRate")
	private BigDecimal childRate = new BigDecimal("100");

	@Column(name = "seatCount")
	private Integer seatCount;

	@Column(name = "meetingPoint")
	private String meetingPoint;

	@Column(name = "driverName")
	private String driverName;

	@Column(name = "driverPhone")
	private String driverPhone;

	@Column(name = "status")
	private String status = "SCHEDULED";

	@Column(name = "cancelReason")
	private String cancelReason;

	@Column(name = "startedAt")
	private LocalDateTime startedAt;

	@Column(name = "finishedAt")
	private LocalDateTime finishedAt;


	// Constructors -------------------------------------------------

	public Departure() {
	}


	// Getters and Setters ----------------------------------------

	public Integer getDepartureId() {
		return departureId;
	}

	public void setDepartureId(Integer departureId) {
		this.departureId = departureId;
	}

	public Integer getTourId() {
		return tourId;
	}

	public void setTourId(Integer tourId) {
		this.tourId = tourId;
	}

	public Integer getVehicleId() {
		return vehicleId;
	}

	public void setVehicleId(Integer vehicleId) {
		this.vehicleId = vehicleId;
	}

	public LocalDateTime getStartAt() {
		return startAt;
	}

	public void setStartAt(LocalDateTime startAt) {
		this.startAt = startAt;
	}

	public LocalDateTime getEndAt() {
		return endAt;
	}

	public void setEndAt(LocalDateTime endAt) {
		this.endAt = endAt;
	}

	public BigDecimal getAdultPrice() {
		return adultPrice;
	}

	public void setAdultPrice(BigDecimal adultPrice) {
		this.adultPrice = adultPrice;
	}

	public BigDecimal getChildRate() {
		return childRate;
	}

	public void setChildRate(BigDecimal childRate) {
		this.childRate = childRate;
	}

	public Integer getSeatCount() {
		return seatCount;
	}

	public void setSeatCount(Integer seatCount) {
		this.seatCount = seatCount;
	}

	public String getMeetingPoint() {
		return meetingPoint;
	}

	public void setMeetingPoint(String meetingPoint) {
		this.meetingPoint = meetingPoint;
	}

	public String getDriverName() {
		return driverName;
	}

	public void setDriverName(String driverName) {
		this.driverName = driverName;
	}

	public String getDriverPhone() {
		return driverPhone;
	}

	public void setDriverPhone(String driverPhone) {
		this.driverPhone = driverPhone;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public String getCancelReason() {
		return cancelReason;
	}

	public void setCancelReason(String cancelReason) {
		this.cancelReason = cancelReason;
	}

	public LocalDateTime getStartedAt() {
		return startedAt;
	}

	public void setStartedAt(LocalDateTime startedAt) {
		this.startedAt = startedAt;
	}

	public LocalDateTime getFinishedAt() {
		return finishedAt;
	}

	public void setFinishedAt(LocalDateTime finishedAt) {
		this.finishedAt = finishedAt;
	}
}
