//--------------------------- MAIN ---------------------------//
//  Filename	:	EventCustomerAccess.java
//  Purpose		:	Entity anh xa bang EventCustomerAccess
//  Create date	:	22/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events
package com.antravel.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Quyền xem sự kiện của tài khoản khách hàng.
 * @author Project Team
 */
@Entity
@Table(name = "EventCustomerAccess")
public class EventCustomerAccess implements Serializable {

	private static final long serialVersionUID = 1L;

	// Private variables ---------------------------------------------

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "accessId")
	private Integer accessId;

	@Column(name = "eventId")
	private Integer eventId;

	@Column(name = "userId")
	private Integer userId;

	@Column(name = "accessRole")
	private String accessRole;

	@Column(name = "accessStatus")
	private String accessStatus;

	@Column(name = "invitedBy")
	private Integer invitedBy;

	@Column(name = "invitedAt")
	private LocalDateTime invitedAt;

	@Column(name = "acceptedAt")
	private LocalDateTime acceptedAt;

	@Column(name = "revokedAt")
	private LocalDateTime revokedAt;


	// Constructors -------------------------------------------------

	public EventCustomerAccess() {
	}


	// Getters and Setters ----------------------------------------

	public Integer getAccessId() {
		return accessId;
	}

	public void setAccessId(Integer accessId) {
		this.accessId = accessId;
	}

	public Integer getEventId() {
		return eventId;
	}

	public void setEventId(Integer eventId) {
		this.eventId = eventId;
	}

	public Integer getUserId() {
		return userId;
	}

	public void setUserId(Integer userId) {
		this.userId = userId;
	}

	public String getAccessRole() {
		return accessRole;
	}

	public void setAccessRole(String accessRole) {
		this.accessRole = accessRole;
	}

	public String getAccessStatus() {
		return accessStatus;
	}

	public void setAccessStatus(String accessStatus) {
		this.accessStatus = accessStatus;
	}

	public Integer getInvitedBy() {
		return invitedBy;
	}

	public void setInvitedBy(Integer invitedBy) {
		this.invitedBy = invitedBy;
	}

	public LocalDateTime getInvitedAt() {
		return invitedAt;
	}

	public void setInvitedAt(LocalDateTime invitedAt) {
		this.invitedAt = invitedAt;
	}

	public LocalDateTime getAcceptedAt() {
		return acceptedAt;
	}

	public void setAcceptedAt(LocalDateTime acceptedAt) {
		this.acceptedAt = acceptedAt;
	}

	public LocalDateTime getRevokedAt() {
		return revokedAt;
	}

	public void setRevokedAt(LocalDateTime revokedAt) {
		this.revokedAt = revokedAt;
	}
}
