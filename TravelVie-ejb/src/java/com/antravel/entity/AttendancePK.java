//--------------------------- MAIN ---------------------------//
//  Filename	:	AttendancePK.java
//  Purpose		:	Khoa chinh ghep cua Attendance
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
 * Khoa chinh ghep cua Attendance.
 * @author Project Team
 */
public class AttendancePK implements Serializable {

	private static final long serialVersionUID = 1L;

	private Integer passengerId;
	private Integer stopId;

	public AttendancePK() {
	}

	public Integer getPassengerId() {
		return passengerId;
	}

	public void setPassengerId(Integer passengerId) {
		this.passengerId = passengerId;
	}

	public Integer getStopId() {
		return stopId;
	}

	public void setStopId(Integer stopId) {
		this.stopId = stopId;
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (!(other instanceof AttendancePK)) {
			return false;
		}
		AttendancePK that = (AttendancePK) other;

		return Objects.equals(passengerId, that.passengerId)
				&& Objects.equals(stopId, that.stopId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(passengerId, stopId);
	}
}
