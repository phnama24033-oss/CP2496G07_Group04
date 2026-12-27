//--------------------------- MAIN ---------------------------//
//  Filename	:	EventCost.java
//  Purpose		:	Entity anh xa bang EventCost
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
 * Entity bang EventCost. Chi nhom truong du an duoc sua file nay.
 * @author Project Team
 */
@Entity
@Table(name = "EventCost")
public class EventCost implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "costId")
	private Integer costId;

	@Column(name = "eventId")
	private Integer eventId;

	@Column(name = "partnerId")
	private Integer partnerId;

	@Column(name = "placeId")
	private Integer placeId;

	@Column(name = "itemName")
	private String itemName;

	@Column(name = "amount")
	private BigDecimal amount;

	@Column(name = "note")
	private String note;

	@Column(name = "isSelected")
	private Boolean isSelected = false;

	@Column(name = "confirmedAt")
	private LocalDateTime confirmedAt;


	// Constructors -------------------------------------------------

	public EventCost() {
	}


	// Getters and Setters ----------------------------------------

	public Integer getCostId() {
		return costId;
	}

	public void setCostId(Integer costId) {
		this.costId = costId;
	}

	public Integer getEventId() {
		return eventId;
	}

	public void setEventId(Integer eventId) {
		this.eventId = eventId;
	}

	public Integer getPartnerId() {
		return partnerId;
	}

	public void setPartnerId(Integer partnerId) {
		this.partnerId = partnerId;
	}

	public Integer getPlaceId() {
		return placeId;
	}

	public void setPlaceId(Integer placeId) {
		this.placeId = placeId;
	}

	public String getItemName() {
		return itemName;
	}

	public void setItemName(String itemName) {
		this.itemName = itemName;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(BigDecimal amount) {
		this.amount = amount;
	}

	public String getNote() {
		return note;
	}

	public void setNote(String note) {
		this.note = note;
	}

	public Boolean getIsSelected() {
		return isSelected;
	}

	public void setIsSelected(Boolean isSelected) {
		this.isSelected = isSelected;
	}

	public LocalDateTime getConfirmedAt() {
		return confirmedAt;
	}

	public void setConfirmedAt(LocalDateTime confirmedAt) {
		this.confirmedAt = confirmedAt;
	}
}
