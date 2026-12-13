//--------------------------- MAIN ---------------------------//
//  Filename	:	TripAssignmentPK.java
//  Purpose		:	Khoa chinh ghep cua TripAssignment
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

import java.io.Serializable;
import java.util.Objects;

/**
 * Khoa chinh ghep cua TripAssignment.
 * @author Project Team
 */
public class TripAssignmentPK implements Serializable {

	private static final long serialVersionUID = 1L;

	private Integer departureId;
	private Integer userId;

	public TripAssignmentPK() {
	}

	public Integer getDepartureId() {
		return departureId;
	}

	public void setDepartureId(Integer departureId) {
		this.departureId = departureId;
	}

	public Integer getUserId() {
		return userId;
	}

	public void setUserId(Integer userId) {
		this.userId = userId;
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (!(other instanceof TripAssignmentPK)) {
			return false;
		}
		TripAssignmentPK that = (TripAssignmentPK) other;

		return Objects.equals(departureId, that.departureId)
				&& Objects.equals(userId, that.userId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(departureId, userId);
	}
}
