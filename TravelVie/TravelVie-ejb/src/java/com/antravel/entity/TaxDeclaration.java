//--------------------------- MAIN ---------------------------//
//  Filename	:	TaxDeclaration.java
//  Purpose		:	Entity anh xa bang TaxDeclaration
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
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Entity bang TaxDeclaration. Chi nhom truong du an duoc sua file nay.
 * @author Project Team
 */
@Entity
@Table(name = "TaxDeclaration")
public class TaxDeclaration implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "declarationId")
	private Integer declarationId;

	@Column(name = "periodMonth")
	private LocalDate periodMonth;

	@Column(name = "outputTax")
	private BigDecimal outputTax = BigDecimal.ZERO;

	@Column(name = "inputTax")
	private BigDecimal inputTax = BigDecimal.ZERO;

	@Column(name = "status")
	private String status = "DRAFT";

	@Column(name = "filedAt")
	private LocalDateTime filedAt;

	@Column(name = "createdBy")
	private Integer createdBy;


	// Constructors -------------------------------------------------

	public TaxDeclaration() {
	}


	// Getters and Setters ----------------------------------------

	public Integer getDeclarationId() {
		return declarationId;
	}

	public void setDeclarationId(Integer declarationId) {
		this.declarationId = declarationId;
	}

	public LocalDate getPeriodMonth() {
		return periodMonth;
	}

	public void setPeriodMonth(LocalDate periodMonth) {
		this.periodMonth = periodMonth;
	}

	public BigDecimal getOutputTax() {
		return outputTax;
	}

	public void setOutputTax(BigDecimal outputTax) {
		this.outputTax = outputTax;
	}

	public BigDecimal getInputTax() {
		return inputTax;
	}

	public void setInputTax(BigDecimal inputTax) {
		this.inputTax = inputTax;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public LocalDateTime getFiledAt() {
		return filedAt;
	}

	public void setFiledAt(LocalDateTime filedAt) {
		this.filedAt = filedAt;
	}

	public Integer getCreatedBy() {
		return createdBy;
	}

	public void setCreatedBy(Integer createdBy) {
		this.createdBy = createdBy;
	}
}
