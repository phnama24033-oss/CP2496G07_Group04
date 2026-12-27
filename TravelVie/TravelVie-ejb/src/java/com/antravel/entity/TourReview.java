//--------------------------- MAIN ---------------------------//
//  Filename	:	TourReview.java
//  Purpose		:	Entity anh xa bang TourReview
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
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Entity bang TourReview. Chi nhom truong du an duoc sua file nay.
 * @author Project Team
 */
@Entity
@Table(name = "TourReview")
public class TourReview implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@Id
	@Column(name = "bookingId")
	private Integer bookingId;

	@Column(name = "guideId")
	private Integer guideId;

	@Column(name = "vehicleRating")
	private Short vehicleRating;

	@Column(name = "hotelRating")
	private Short hotelRating;

	@Column(name = "programRating")
	private Short programRating;

	@Column(name = "guideRating")
	private Short guideRating;

	@Column(name = "priceRating")
	private Short priceRating;

	@Column(name = "content")
	private String content;

	@Column(name = "reply")
	private String reply;

	@Column(name = "status")
	private String status = "VISIBLE";

	@Column(name = "createdAt")
	private LocalDateTime createdAt = LocalDateTime.now();


	// Constructors -------------------------------------------------

	public TourReview() {
	}


	// Getters and Setters ----------------------------------------

	public Integer getBookingId() {
		return bookingId;
	}

	public void setBookingId(Integer bookingId) {
		this.bookingId = bookingId;
	}

	public Integer getGuideId() {
		return guideId;
	}

	public void setGuideId(Integer guideId) {
		this.guideId = guideId;
	}

	public Short getVehicleRating() {
		return vehicleRating;
	}

	public void setVehicleRating(Short vehicleRating) {
		this.vehicleRating = vehicleRating;
	}

	public Short getHotelRating() {
		return hotelRating;
	}

	public void setHotelRating(Short hotelRating) {
		this.hotelRating = hotelRating;
	}

	public Short getProgramRating() {
		return programRating;
	}

	public void setProgramRating(Short programRating) {
		this.programRating = programRating;
	}

	public Short getGuideRating() {
		return guideRating;
	}

	public void setGuideRating(Short guideRating) {
		this.guideRating = guideRating;
	}

	public Short getPriceRating() {
		return priceRating;
	}

	public void setPriceRating(Short priceRating) {
		this.priceRating = priceRating;
	}

	public String getContent() {
		return content;
	}

	public void setContent(String content) {
		this.content = content;
	}

	public String getReply() {
		return reply;
	}

	public void setReply(String reply) {
		this.reply = reply;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}
}
