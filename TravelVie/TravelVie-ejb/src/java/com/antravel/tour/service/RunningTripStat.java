//--------------------------- MAIN ---------------------------//
//  Filename	:	RunningTripStat.java
//  Purpose		:	Tình trạng một chuyến đang chạy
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
import com.antravel.entity.Departure;
import com.antravel.entity.StopCheckin;
import com.antravel.entity.TripLocation;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Tiến độ, độ trễ và GPS của một chuyến đang chạy tại thời điểm tải.
 * @author Project Team
 */
public final class RunningTripStat implements Serializable {

	private static final long serialVersionUID = 1L;

	/** Quá giờ dự kiến nhưng chưa check-in điểm tiếp theo. */
	public static final String CONDITION_OVERDUE = "OVERDUE";
	/** Có điểm dừng đến trễ. */
	public static final String CONDITION_LATE = "LATE";
	/** Đúng giờ. */
	public static final String CONDITION_ON_TIME = "ON_TIME";

	private final Departure departure;
	private final String tourName;
	private final TripItinerary itinerary;
	private final List<TripLocation> track;
	private final long overdueMinutes;
	private final boolean gpsLost;
	private final List<TripContact> guides;

	/**
	 * @param departure Chuyến
	 * @param tourName Tên tour
	 * @param itinerary Hành trình
	 * @param track Vị trí GPS theo thời gian
	 * @param guides Hướng dẫn viên của chuyến
	 * @param now Thời điểm tính
	 */
	RunningTripStat(Departure departure, String tourName,
			TripItinerary itinerary, List<TripLocation> track,
			List<TripContact> guides, LocalDateTime now) {
		TripStop next = itinerary.getNextStop();
		this.departure = departure;
		this.tourName = tourName;
		this.itinerary = itinerary;
		this.track = track;
		this.guides = guides;
		this.overdueMinutes = next == null ? 0 : next.getOverdueMinutes(now);
		this.gpsLost = track.isEmpty() || track.get(track.size() - 1)
				.getRecordedAt().isBefore(
						now.minusMinutes(TourRules.GPS_LOST_MINUTES));
	}

	public Departure getDeparture() {
		return departure;
	}

	public String getTourName() {
		return tourName;
	}

	public TripItinerary getItinerary() {
		return itinerary;
	}

	public List<TripLocation> getTrack() {
		return track;
	}

	/**
	 * @return Hướng dẫn viên của chuyến, rỗng nếu chưa phân công
	 */
	public List<TripContact> getGuides() {
		return guides;
	}

	/**
	 * @return Tên điểm tiếp theo, null nếu đã đi hết
	 */
	public String getNextStopName() {
		TripStop next = itinerary.getNextStop();
		return next == null ? null : next.getPlaceName();
	}

	public long getOverdueMinutes() {
		return overdueMinutes;
	}

	public boolean isOverdue() {
		return overdueMinutes > IConstants.LATE_MINUTES;
	}

	/**
	 * @return Số điểm dừng đến trễ quá ngưỡng cho phép
	 */
	public long getDelayCount() {
		return itinerary.getStops().stream().map(TripStop::getCheckin)
				.filter(checkin -> checkin != null
						&& checkin.getDelayMinutes() != null
						&& checkin.getDelayMinutes()
								> IConstants.LATE_MINUTES)
				.count();
	}

	/**
	 * @return Độ trễ lớn nhất tính theo phút, 0 nếu chưa check-in
	 */
	public int getMaxDelayMinutes() {
		return itinerary.getStops().stream().map(TripStop::getCheckin)
				.filter(Objects::nonNull).map(StopCheckin::getDelayMinutes)
				.filter(Objects::nonNull)
				.max(Integer::compareTo).orElse(0);
	}

	/**
	 * @return true nếu quá lâu không có vị trí mới
	 */
	public boolean isGpsLost() {
		return gpsLost;
	}

	/**
	 * Mỗi chuyến chỉ thuộc một nhóm, ưu tiên quá giờ rồi đến có điểm trễ.
	 * @return Nhóm tình trạng
	 */
	public String getCondition() {
		if (isOverdue()) {
			return CONDITION_OVERDUE;
		}
		return getDelayCount() > 0 ? CONDITION_LATE : CONDITION_ON_TIME;
	}

	/**
	 * Mức cần xử lý, số nhỏ được xếp lên đầu danh sách.
	 * @return 0 quá giờ, 1 có điểm trễ, 2 mất GPS, 3 bình thường
	 */
	public int getUrgency() {
		if (isOverdue()) {
			return 0;
		}
		if (getDelayCount() > 0) {
			return 1;
		}
		return gpsLost ? 2 : 3;
	}
}
