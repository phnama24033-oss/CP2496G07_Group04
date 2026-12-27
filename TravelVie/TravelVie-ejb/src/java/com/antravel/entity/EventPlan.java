//--------------------------- MAIN ---------------------------//
//  Filename	:	EventPlan.java
//  Purpose		:	Entity anh xa bang EventPlan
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
 * Entity bang EventPlan. Chi nhom truong du an duoc sua file nay.
 * @author Project Team
 */
@Entity
@Table(name = "EventPlan")
public class EventPlan implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "eventId")
	private Integer eventId;

	@Column(name = "operatorId")
	private Integer operatorId;

	@Column(name = "placeId")
	private Integer placeId;

	@Column(name = "eventName")
	private String eventName;

	@Column(name = "eventType")
	private String eventType;

	@Column(name = "startAt")
	private LocalDateTime startAt;

	@Column(name = "endAt")
	private LocalDateTime endAt;

	@Column(name = "guestCount")
	private Integer guestCount;

	@Column(name = "budgetLimit")
	private BigDecimal budgetLimit;

	@Column(name = "status")
	private String status = "DRAFT";

	@Column(name = "reviewerId")
	private Integer reviewerId;

	@Column(name = "reviewNote")
	private String reviewNote;

	@Column(name = "summaryNote")
	private String summaryNote;

	@Column(name = "customerPublishedAt")
	private LocalDateTime customerPublishedAt;


	// Constructors -------------------------------------------------

	public EventPlan() {
	}


	// Getters and Setters ----------------------------------------

	public Integer getEventId() {
		return eventId;
	}

	public void setEventId(Integer eventId) {
		this.eventId = eventId;
	}

	public Integer getOperatorId() {
		return operatorId;
	}

	public void setOperatorId(Integer operatorId) {
		this.operatorId = operatorId;
	}

	public Integer getPlaceId() {
		return placeId;
	}

	public void setPlaceId(Integer placeId) {
		this.placeId = placeId;
	}

	public String getEventName() {
		return eventName;
	}

	public void setEventName(String eventName) {
		this.eventName = eventName;
	}

	public String getEventType() {
		return eventType;
	}

	public void setEventType(String eventType) {
		this.eventType = eventType;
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

	public Integer getGuestCount() {
		return guestCount;
	}

	public void setGuestCount(Integer guestCount) {
		this.guestCount = guestCount;
	}

	public BigDecimal getBudgetLimit() {
		return budgetLimit;
	}

	public void setBudgetLimit(BigDecimal budgetLimit) {
		this.budgetLimit = budgetLimit;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public Integer getReviewerId() {
		return reviewerId;
	}

	public void setReviewerId(Integer reviewerId) {
		this.reviewerId = reviewerId;
	}

	public String getReviewNote() {
		return reviewNote;
	}

	public void setReviewNote(String reviewNote) {
		this.reviewNote = reviewNote;
	}

	public String getSummaryNote() {
		return summaryNote;
	}

	public void setSummaryNote(String summaryNote) {
		this.summaryNote = summaryNote;
	}

	public LocalDateTime getCustomerPublishedAt() {
		return customerPublishedAt;
	}

	public void setCustomerPublishedAt(LocalDateTime customerPublishedAt) {
		this.customerPublishedAt = customerPublishedAt;
	}
}
