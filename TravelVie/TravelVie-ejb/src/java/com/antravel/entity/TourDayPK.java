//--------------------------- MAIN ---------------------------//
//  Filename	:	TourDayPK.java
//  Purpose		:	Khoa chinh ghep cua TourDay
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
 * Khoa chinh ghep cua TourDay.
 * @author Project Team
 */
public class TourDayPK implements Serializable {

	private static final long serialVersionUID = 1L;

	private Integer tourId;
	private Integer dayNumber;

	public TourDayPK() {
	}

	public Integer getTourId() {
		return tourId;
	}

	public void setTourId(Integer tourId) {
		this.tourId = tourId;
	}

	public Integer getDayNumber() {
		return dayNumber;
	}

	public void setDayNumber(Integer dayNumber) {
		this.dayNumber = dayNumber;
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (!(other instanceof TourDayPK)) {
			return false;
		}
		TourDayPK that = (TourDayPK) other;

		return Objects.equals(tourId, that.tourId)
				&& Objects.equals(dayNumber, that.dayNumber);
	}

	@Override
	public int hashCode() {
		return Objects.hash(tourId, dayNumber);
	}
}
