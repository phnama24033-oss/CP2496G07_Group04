//--------------------------- MAIN ---------------------------//
//  Filename	:	ScheduleConflict.java
//  Purpose		:	Một chuyến bị trùng lịch khi phân công nhân sự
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

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Chuyến nhân sự đã nhận và khoảng thời gian bị trùng với chuyến đang xếp.
 * @author Project Team
 */
public final class ScheduleConflict implements Serializable {

	private static final long serialVersionUID = 1L;

	private final String tourName;
	private final LocalDateTime fromTime;
	private final LocalDateTime toTime;

	/**
	 * @param tourName Tên chuyến đã nhận
	 * @param fromTime Lúc bắt đầu trùng
	 * @param toTime Lúc hết trùng
	 */
	public ScheduleConflict(String tourName, LocalDateTime fromTime,
			LocalDateTime toTime) {
		this.tourName = tourName;
		this.fromTime = fromTime;
		this.toTime = toTime;
	}

	public String getTourName() {
		return tourName;
	}

	public LocalDateTime getFromTime() {
		return fromTime;
	}

	public LocalDateTime getToTime() {
		return toTime;
	}
}
