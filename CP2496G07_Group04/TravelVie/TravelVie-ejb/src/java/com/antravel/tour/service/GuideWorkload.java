//--------------------------- MAIN ---------------------------//
//  Filename	:	GuideWorkload.java
//  Purpose		:	Lịch dẫn tour của một hướng dẫn viên trong tháng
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
import java.util.ArrayList;
import java.util.List;

/**
 * Các chuyến một hướng dẫn viên nhận trong tháng, có đánh dấu trùng lịch.
 * @author Project Team
 */
public final class GuideWorkload implements Serializable {

	private static final long serialVersionUID = 1L;

	private final Integer guideId;
	private final String fullName;
	private final List<GuideTrip> trips = new ArrayList<GuideTrip>();
	private int laneCount = 1;

	GuideWorkload(Integer guideId, String fullName) {
		this.guideId = guideId;
		this.fullName = fullName;
	}

	/**
	 * Thêm một chuyến. Chuyến phải được thêm theo giờ khởi hành tăng dần.
	 * @param departure Chuyến
	 * @param tourName Tên tour
	 */
	void addTrip(Departure departure, String tourName) {
		GuideTrip added = new GuideTrip(departure, tourName);
		for (GuideTrip trip : trips) {
			if (trip.departure.getEndAt().isAfter(departure.getStartAt())) {
				trip.conflicted = true;
				added.conflicted = true;
			}
		}
		// Tìm hàng trống đầu tiên để các khối trùng giờ không đè lên nhau
		while (isLaneBusy(added)) {
			added.lane++;
		}
		laneCount = Math.max(laneCount, added.lane + 1);
		trips.add(added);
	}

	private boolean isLaneBusy(GuideTrip added) {
		return trips.stream().anyMatch(trip -> trip.lane == added.lane
				&& trip.departure.getEndAt().isAfter(
						added.departure.getStartAt()));
	}

	public Integer getGuideId() {
		return guideId;
	}

	public String getFullName() {
		return fullName;
	}

	public List<GuideTrip> getTrips() {
		return trips;
	}

	public int getTripCount() {
		return trips.size();
	}

	/**
	 * @return Số hàng cần để vẽ các khối không đè nhau
	 */
	public int getLaneCount() {
		return laneCount;
	}

	/**
	 * Một chuyến trên dải lịch.
	 */
	public static final class GuideTrip implements Serializable {

		private static final long serialVersionUID = 1L;
		private final Departure departure;
		private final String tourName;
		private boolean conflicted;
		private int lane;

		GuideTrip(Departure departure, String tourName) {
			this.departure = departure;
			this.tourName = tourName;
		}

		public Departure getDeparture() {
			return departure;
		}

		public String getTourName() {
			return tourName;
		}

		/**
		 * @return true nếu trùng giờ với chuyến khác của cùng người
		 */
		public boolean isConflicted() {
			return conflicted;
		}

		/**
		 * @return Thứ tự hàng của khối, bắt đầu từ 0
		 */
		public int getLane() {
			return lane;
		}
	}
}
