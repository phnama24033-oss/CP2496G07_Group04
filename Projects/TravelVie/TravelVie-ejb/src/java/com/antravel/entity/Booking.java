//--------------------------- MAIN ---------------------------//
//  Filename	:	Booking.java
//  Purpose		:	Entity anh xa bang Booking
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
 * Entity bang Booking. Chi nhom truong du an duoc sua file nay.
 * @author Project Team
 */
@Entity
@Table(name = "Booking")
public class Booking implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "bookingId")
	private Integer bookingId;

	@Column(name = "departureId")
	private Integer departureId;

	@Column(name = "customerId")
	private Integer customerId;

	@Column(name = "createdBy")
	private Integer createdBy;

	@Column(name = "contactName")
	private String contactName;

	@Column(name = "contactPhone")
	private String contactPhone;

	@Column(name = "contactEmail")
	private String contactEmail;

	@Column(name = "adultCount")
	private Integer adultCount;

	@Column(name = "childCount")
	private Integer childCount = 0;

	@Column(name = "insuranceId")
	private Integer insuranceId;

	@Column(name = "insuranceFee")
	private BigDecimal insuranceFee = BigDecimal.ZERO;

	@Column(name = "totalAmount")
	private BigDecimal totalAmount;

	@Column(name = "status")
	private String status = "HOLDING";

	@Column(name = "priority")
	private Short priority = 3;

	@Column(name = "holdUntil")
	private LocalDateTime holdUntil;

	@Column(name = "resentAt")
	private LocalDateTime resentAt;

	@Column(name = "statusNote")
	private String statusNote;

	@Column(name = "cancelledAt")
	private LocalDateTime cancelledAt;

	@Column(name = "createdAt")
	private LocalDateTime createdAt = LocalDateTime.now();


	// Constructors -------------------------------------------------

	public Booking() {
	}


	// Getters and Setters ----------------------------------------

	public Integer getBookingId() {
		return bookingId;
	}

	public void setBookingId(Integer bookingId) {
		this.bookingId = bookingId;
	}

	public Integer getDepartureId() {
		return departureId;
	}

	public void setDepartureId(Integer departureId) {
		this.departureId = departureId;
	}

	public Integer getCustomerId() {
		return customerId;
	}

	public void setCustomerId(Integer customerId) {
		this.customerId = customerId;
	}

	public Integer getCreatedBy() {
		return createdBy;
	}

	public void setCreatedBy(Integer createdBy) {
		this.createdBy = createdBy;
	}

	public String getContactName() {
		return contactName;
	}

	public void setContactName(String contactName) {
		this.contactName = contactName;
	}

	public String getContactPhone() {
		return contactPhone;
	}

	public void setContactPhone(String contactPhone) {
		this.contactPhone = contactPhone;
	}

	public String getContactEmail() {
		return contactEmail;
	}

	public void setContactEmail(String contactEmail) {
		this.contactEmail = contactEmail;
	}

	public Integer getAdultCount() {
		return adultCount;
	}

	public void setAdultCount(Integer adultCount) {
		this.adultCount = adultCount;
	}

	public Integer getChildCount() {
		return childCount;
	}

	public void setChildCount(Integer childCount) {
		this.childCount = childCount;
	}

	public Integer getInsuranceId() {
		return insuranceId;
	}

	public void setInsuranceId(Integer insuranceId) {
		this.insuranceId = insuranceId;
	}

	public BigDecimal getInsuranceFee() {
		return insuranceFee;
	}

	public void setInsuranceFee(BigDecimal insuranceFee) {
		this.insuranceFee = insuranceFee;
	}

	public BigDecimal getTotalAmount() {
		return totalAmount;
	}

	public void setTotalAmount(BigDecimal totalAmount) {
		this.totalAmount = totalAmount;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public Short getPriority() {
		return priority;
	}

	public void setPriority(Short priority) {
		this.priority = priority;
	}

	public LocalDateTime getHoldUntil() {
		return holdUntil;
	}

	public void setHoldUntil(LocalDateTime holdUntil) {
		this.holdUntil = holdUntil;
	}

	public LocalDateTime getResentAt() {
		return resentAt;
	}

	public void setResentAt(LocalDateTime resentAt) {
		this.resentAt = resentAt;
	}

	public String getStatusNote() {
		return statusNote;
	}

	public void setStatusNote(String statusNote) {
		this.statusNote = statusNote;
	}

	public LocalDateTime getCancelledAt() {
		return cancelledAt;
	}

	public void setCancelledAt(LocalDateTime cancelledAt) {
		this.cancelledAt = cancelledAt;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}
}
