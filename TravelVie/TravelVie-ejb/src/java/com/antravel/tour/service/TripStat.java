//--------------------------- MAIN ---------------------------//
//  Filename	:	TripStat.java
//  Purpose		:	Một chuyến kèm tên tour và số chỗ
//  Create date	:	26/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.service;

import com.antravel.entity.Departure;
import java.io.Serializable;

/**
 * Chuyến khởi hành kèm tên tour và số chỗ đã bán, còn lại.
 * @author Project Team
 */
public final class TripStat implements Serializable {

	private static final long serialVersionUID = 1L;

	private final Departure departure;
	private final String tourName;
	private final int soldCount;
	private final int freeCount;

	/**
	 * @param departure Chuyến
	 * @param tourName Tên tour
	 * @param soldCount Số chỗ đã bán, 0 nếu không cần
	 * @param freeCount Số chỗ còn, 0 nếu không cần
	 */
	public TripStat(Departure departure, String tourName, int soldCount,
			int freeCount) {
		this.departure = departure;
		this.tourName = tourName;
		this.soldCount = soldCount;
		this.freeCount = freeCount;
	}

	public Departure getDeparture() {
		return departure;
	}

	public String getTourName() {
		return tourName;
	}

	public int getSoldCount() {
		return soldCount;
	}

	public int getFreeCount() {
		return freeCount;
	}
}
