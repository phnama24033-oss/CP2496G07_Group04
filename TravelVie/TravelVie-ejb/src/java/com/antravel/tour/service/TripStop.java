//--------------------------- MAIN ---------------------------//
//  Filename	:	TripStop.java
//  Purpose		:	Một điểm dừng trên hành trình của chuyến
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

import com.antravel.common.IConstants;
import com.antravel.entity.DmPlace;
import com.antravel.entity.StopCheckin;
import com.antravel.entity.TourStop;
import java.io.Serializable;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Điểm dừng kèm địa điểm, giờ dự kiến và check-in của một chuyến cụ thể.
 * @author Project Team
 */
public final class TripStop implements Serializable {

	private static final long serialVersionUID = 1L;

	/** Đã check-in. */
	public static final String STATE_DONE = "DONE";
	/** Điểm đoàn sẽ đến tiếp theo. */
	public static final String STATE_NEXT = "NEXT";
	/** Chưa đến. */
	public static final String STATE_WAITING = "WAITING";
	/** Đoàn đã đi tiếp nhưng điểm này không có check-in. */
	public static final String STATE_MISSED = "MISSED";

	private final TourStop stop;
	private final DmPlace place;
	private final StopCheckin checkin;
	private final LocalDateTime plannedAt;
	private final String state;

	TripStop(TourStop stop, DmPlace place, StopCheckin checkin,
			LocalDateTime plannedAt, String state) {
		this.stop = stop;
		this.place = place;
		this.checkin = checkin;
		this.plannedAt = plannedAt;
		this.state = state;
	}

	public TourStop getStop() {
		return stop;
	}

	/**
	 * @return Địa điểm, null nếu không tìm thấy
	 */
	public DmPlace getPlace() {
		return place;
	}

	public String getPlaceName() {
		return place == null ? "Địa điểm #" + stop.getPlaceId()
				: place.getPlaceName();
	}

	/**
	 * @return Check-in, null nếu chưa đến
	 */
	public StopCheckin getCheckin() {
		return checkin;
	}

	/**
	 * @return Giờ dự kiến, null nếu lịch trình không ghi giờ
	 */
	public LocalDateTime getPlannedAt() {
		return plannedAt;
	}

	public String getState() {
		return state;
	}

	/**
	 * Số phút đã quá giờ dự kiến mà chưa check-in. Trang, thống kê và tác vụ
	 * nhắc cùng gọi hàm này để không tính khác nhau.
	 * @param now Thời điểm tính
	 * @return Số phút, 0 nếu đã check-in, chưa đến giờ hoặc không ghi giờ
	 */
	public long getOverdueMinutes(LocalDateTime now) {
		return checkin != null || plannedAt == null ? 0
				: Math.max(0, Duration.between(plannedAt, now).toMinutes());
	}

	/**
	 * Tiêu đề cố định theo điểm dừng, dùng để nhận ra lời nhắc đã gửi.
	 * @param stop Điểm dừng
	 * @return Tiêu đề lời nhắc
	 */
	static String reminderTitle(TourStop stop) {
		return "Quá giờ check-in: Ngày " + stop.getDayNumber()
				+ ", điểm " + stop.getStopOrder();
	}

	/**
	 * @return true khi đã đến nhưng trễ quá ngưỡng cho phép
	 */
	public boolean isLate() {
		return checkin != null && checkin.getDelayMinutes() != null
				&& checkin.getDelayMinutes() > IConstants.LATE_MINUTES;
	}
}
