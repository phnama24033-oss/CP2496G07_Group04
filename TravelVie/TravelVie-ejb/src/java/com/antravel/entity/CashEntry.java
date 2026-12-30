//--------------------------- MAIN ---------------------------//
//  Filename	:	CashEntry.java
//  Purpose		:	Entity anh xa bang CashEntry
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
 * Entity bang CashEntry. Chi nhom truong du an duoc sua file nay.
 * @author Project Team
 */
@Entity
@Table(name = "CashEntry")
public class CashEntry implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "entryId")
	private Integer entryId;

	@Column(name = "direction")
	private String direction;

	@Column(name = "entryType")
	private String entryType;

	@Column(name = "status")
	private String status = "PAID";

	@Column(name = "amount")
	private BigDecimal amount;

	@Column(name = "taxRate")
	private BigDecimal taxRate = BigDecimal.ZERO;

	@Column(name = "taxAmount", insertable = false,
			updatable = false)
	private BigDecimal taxAmount;

	@Column(name = "payMethod")
	private String payMethod;

	@Column(name = "referenceCode")
	private String referenceCode;

	@Column(name = "bookingId")
	private Integer bookingId;

	@Column(name = "debtId")
	private Integer debtId;

	@Column(name = "taxDeclarationId")
	private Integer taxDeclarationId;

	@Column(name = "departureId")
	private Integer departureId;

	@Column(name = "eventId")
	private Integer eventId;

	@Column(name = "payeeId")
	private Integer payeeId;

	@Column(name = "createdBy")
	private Integer createdBy;

	@Column(name = "note")
	private String note;

	@Column(name = "entryAt")
	private LocalDateTime entryAt = LocalDateTime.now();

	@Column(name = "reconciledAt")
	private LocalDateTime reconciledAt;


	// Constructors -------------------------------------------------

	public CashEntry() {
	}


	// Getters and Setters ----------------------------------------

	public Integer getEntryId() {
		return entryId;
	}

	public void setEntryId(Integer entryId) {
		this.entryId = entryId;
	}

	public String getDirection() {
		return direction;
	}

	public void setDirection(String direction) {
		this.direction = direction;
	}

	public String getEntryType() {
		return entryType;
	}

	public void setEntryType(String entryType) {
		this.entryType = entryType;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(BigDecimal amount) {
		this.amount = amount;
	}

	public BigDecimal getTaxRate() {
		return taxRate;
	}

	public void setTaxRate(BigDecimal taxRate) {
		this.taxRate = taxRate;
	}

	public BigDecimal getTaxAmount() {
		return taxAmount;
	}

	public String getPayMethod() {
		return payMethod;
	}

	public void setPayMethod(String payMethod) {
		this.payMethod = payMethod;
	}

	public String getReferenceCode() {
		return referenceCode;
	}

	public void setReferenceCode(String referenceCode) {
		this.referenceCode = referenceCode;
	}

	public Integer getBookingId() {
		return bookingId;
	}

	public void setBookingId(Integer bookingId) {
		this.bookingId = bookingId;
	}

	public Integer getDebtId() {
		return debtId;
	}

	public void setDebtId(Integer debtId) {
		this.debtId = debtId;
	}

	public Integer getTaxDeclarationId() {
		return taxDeclarationId;
	}

	public void setTaxDeclarationId(Integer taxDeclarationId) {
		this.taxDeclarationId = taxDeclarationId;
	}

	public Integer getDepartureId() {
		return departureId;
	}

	public void setDepartureId(Integer departureId) {
		this.departureId = departureId;
	}

	public Integer getEventId() {
		return eventId;
	}

	public void setEventId(Integer eventId) {
		this.eventId = eventId;
	}

	public Integer getPayeeId() {
		return payeeId;
	}

	public void setPayeeId(Integer payeeId) {
		this.payeeId = payeeId;
	}

	public Integer getCreatedBy() {
		return createdBy;
	}

	public void setCreatedBy(Integer createdBy) {
		this.createdBy = createdBy;
	}

	public String getNote() {
		return note;
	}

	public void setNote(String note) {
		this.note = note;
	}

	public LocalDateTime getEntryAt() {
		return entryAt;
	}

	public void setEntryAt(LocalDateTime entryAt) {
		this.entryAt = entryAt;
	}

	public LocalDateTime getReconciledAt() {
		return reconciledAt;
	}

	public void setReconciledAt(LocalDateTime reconciledAt) {
		this.reconciledAt = reconciledAt;
	}
}
