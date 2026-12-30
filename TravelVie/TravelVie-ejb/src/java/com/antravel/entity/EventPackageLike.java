package com.antravel.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.LocalDateTime;

/** Mot luot tha tim: moi nguoi mot lan. */
@Entity
@Table(name = "EventPackageLike")
@IdClass(EventPackageLikePK.class)
public class EventPackageLike implements Serializable {

	private static final long serialVersionUID = 1L;

	@Id
	@Column(name = "packageId")
	private Integer packageId;

	@Id
	@Column(name = "userId")
	private Integer userId;

	@Column(name = "createdAt")
	private LocalDateTime createdAt = LocalDateTime.now();

	public EventPackageLike() {
	}

	public EventPackageLike(Integer packageId, Integer userId) {
		this.packageId = packageId;
		this.userId = userId;
	}

	public Integer getPackageId() {
		return packageId;
	}

	public Integer getUserId() {
		return userId;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}
}
