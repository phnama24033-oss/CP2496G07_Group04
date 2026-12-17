//--------------------------- MAIN ---------------------------//
//  Filename	:	DmInsurance.java
//  Purpose		:	Entity anh xa bang DmInsurance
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

/**
 * Entity bang DmInsurance. Chi nhom truong du an duoc sua file nay.
 * @author Project Team
 */
@Entity
@Table(name = "DmInsurance")
public class DmInsurance implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "insuranceId")
	private Integer insuranceId;

	@Column(name = "partnerId")
	private Integer partnerId;

	@Column(name = "planName")
	private String planName;

	@Column(name = "benefits")
	private String benefits;

	@Column(name = "feePerDay")
	private BigDecimal feePerDay;

	@Column(name = "feeType")
	private String feeType;

	@Column(name = "feeAmount")
	private BigDecimal feeAmount;

	@Column(name = "payoutRate")
	private BigDecimal payoutRate = BigDecimal.valueOf(100);

	@Column(name = "minAge")
	private Short minAge = 0;

	@Column(name = "maxAge")
	private Short maxAge = 100;

	@Column(name = "validFrom")
	private LocalDate validFrom;

	@Column(name = "validTo")
	private LocalDate validTo;

	@Column(name = "priority")
	private Short priority = 3;

	@Column(name = "isHidden")
	private Boolean isHidden = false;


	// Constructors -------------------------------------------------

	public DmInsurance() {
	}


	// Getters and Setters ----------------------------------------

	public Integer getInsuranceId() {
		return insuranceId;
	}

	public void setInsuranceId(Integer insuranceId) {
		this.insuranceId = insuranceId;
	}

	public Integer getPartnerId() {
		return partnerId;
	}

	public void setPartnerId(Integer partnerId) {
		this.partnerId = partnerId;
	}

	public String getPlanName() {
		return planName;
	}

	public void setPlanName(String planName) {
		this.planName = planName;
	}

	public String getBenefits() {
		return benefits;
	}

	public void setBenefits(String benefits) {
		this.benefits = benefits;
	}

	public BigDecimal getFeePerDay() {
		return feePerDay;
	}

	public void setFeePerDay(BigDecimal feePerDay) {
		this.feePerDay = feePerDay;
	}

	public String getFeeType() { return feeType; }
	public void setFeeType(String feeType) { this.feeType = feeType; }
	public BigDecimal getFeeAmount() { return feeAmount; }
	public void setFeeAmount(BigDecimal feeAmount) { this.feeAmount = feeAmount; }
	public BigDecimal getPayoutRate() { return payoutRate; }
	public void setPayoutRate(BigDecimal payoutRate) { this.payoutRate = payoutRate; }

	public Short getMinAge() {
		return minAge;
	}

	public void setMinAge(Short minAge) {
		this.minAge = minAge;
	}

	public Short getMaxAge() {
		return maxAge;
	}

	public void setMaxAge(Short maxAge) {
		this.maxAge = maxAge;
	}

	public LocalDate getValidFrom() {
		return validFrom;
	}

	public void setValidFrom(LocalDate validFrom) {
		this.validFrom = validFrom;
	}

	public LocalDate getValidTo() {
		return validTo;
	}

	public void setValidTo(LocalDate validTo) {
		this.validTo = validTo;
	}

	public Short getPriority() {
		return priority;
	}

	public void setPriority(Short priority) {
		this.priority = priority;
	}

	public Boolean getIsHidden() {
		return isHidden;
	}

	public void setIsHidden(Boolean isHidden) {
		this.isHidden = isHidden;
	}
}
