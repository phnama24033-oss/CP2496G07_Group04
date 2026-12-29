//  Filename	:	EventPackage.java
//  Purpose	:	Entity goi su kien mau
//  Create date	:	29/12/2026
//  Author	:	Project Team
//  Version	:	1.0
//  Copyright	:	An Travel and Events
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

/** Gói sự kiện mẫu, chưa gắn với khách hàng nào. */
@Entity
@Table(name = "EventPackage")
public class EventPackage implements Serializable {

	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "packageId")
	private Integer packageId;

	@Column(name = "packageName")
	private String packageName;

	@Column(name = "eventType")
	private String eventType;

	@Column(name = "description")
	private String description;

	@Column(name = "imageUrl")
	private String imageUrl;

	@Column(name = "locationName")
	private String locationName;

	@Column(name = "latitude")
	private BigDecimal latitude;

	@Column(name = "longitude")
	private BigDecimal longitude;

	@Column(name = "minGuests")
	private Integer minGuests;

	@Column(name = "maxGuests")
	private Integer maxGuests;

	@Column(name = "basePrice")
	private BigDecimal basePrice;

	@Column(name = "status")
	private String status;

	@Column(name = "creatorId")
	private Integer creatorId;

	@Column(name = "createdAt")
	private LocalDateTime createdAt;

	@Column(name = "reviewerId")
	private Integer reviewerId;

	@Column(name = "reviewNote")
	private String reviewNote;

	public Integer getPackageId() {
		return packageId;
	}

	public void setPackageId(Integer packageId) {
		this.packageId = packageId;
	}

	public String getPackageName() {
		return packageName;
	}

	public void setPackageName(String packageName) {
		this.packageName = packageName;
	}

	public String getEventType() {
		return eventType;
	}

	public void setEventType(String eventType) {
		this.eventType = eventType;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getImageUrl() {
		return imageUrl;
	}

	public void setImageUrl(String imageUrl) {
		this.imageUrl = imageUrl;
	}

	public String getLocationName() {
		return locationName;
	}

	public void setLocationName(String locationName) {
		this.locationName = locationName;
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

	public Integer getMinGuests() {
		return minGuests;
	}

	public void setMinGuests(Integer minGuests) {
		this.minGuests = minGuests;
	}

	public Integer getMaxGuests() {
		return maxGuests;
	}

	public void setMaxGuests(Integer maxGuests) {
		this.maxGuests = maxGuests;
	}

	public BigDecimal getBasePrice() {
		return basePrice;
	}

	public void setBasePrice(BigDecimal basePrice) {
		this.basePrice = basePrice;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public Integer getCreatorId() {
		return creatorId;
	}

	public void setCreatorId(Integer creatorId) {
		this.creatorId = creatorId;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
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
}
