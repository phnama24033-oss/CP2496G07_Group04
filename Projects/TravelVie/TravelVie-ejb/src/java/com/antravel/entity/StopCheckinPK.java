//--------------------------- MAIN ---------------------------//
//  Filename	:	StopCheckinPK.java
//  Purpose		:	Khoa chinh ghep cua StopCheckin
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
 * Khoa chinh ghep cua StopCheckin.
 * @author Project Team
 */
public class StopCheckinPK implements Serializable {

	private static final long serialVersionUID = 1L;

	private Integer departureId;
	private Integer stopId;

	public StopCheckinPK() {
	}

	public Integer getDepartureId() {
		return departureId;
	}

	public void setDepartureId(Integer departureId) {
		this.departureId = departureId;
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
		if (!(other instanceof StopCheckinPK)) {
			return false;
		}
		StopCheckinPK that = (StopCheckinPK) other;

		return Objects.equals(departureId, that.departureId)
				&& Objects.equals(stopId, that.stopId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(departureId, stopId);
	}
}
