//--------------------------- MAIN ---------------------------//
//  Filename	:	TripItinerary.java
//  Purpose		:	Hành trình của một chuyến theo thứ tự điểm dừng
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
import com.antravel.entity.DmPlace;
import com.antravel.entity.StopCheckin;
import com.antravel.entity.TourStop;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Ghép lịch trình của tour với check-in của chuyến. Các trang dùng chung lớp
 * này để tiến độ và điểm tiếp theo được tính giống nhau.
 * @author Project Team
 */
public final class TripItinerary implements Serializable {

	private static final long serialVersionUID = 1L;

	private final List<TripStop> stops;
	private final int checkedCount;

	/**
	 * @param departure Chuyến
	 * @param tourStops Điểm dừng theo thứ tự lịch trình
	 * @param places Địa điểm theo mã
	 * @param checkins Các check-in của chuyến
	 */
	public TripItinerary(Departure departure, List<TourStop> tourStops,
			Map<Integer, DmPlace> places, List<StopCheckin> checkins) {
		List<StopCheckin> found = new ArrayList<StopCheckin>();
		int lastChecked = -1;
		int checked = 0;
		for (int i = 0; i < tourStops.size(); i++) {
			StopCheckin checkin = findCheckin(checkins,
					tourStops.get(i).getStopId());
			found.add(checkin);
			if (checkin != null) {
				lastChecked = i;
				checked++;
			}
		}
		this.stops = new ArrayList<TripStop>();
		this.checkedCount = checked;
		for (int i = 0; i < tourStops.size(); i++) {
			TourStop stop = tourStops.get(i);
			this.stops.add(new TripStop(stop, places.get(stop.getPlaceId()),
					found.get(i), plannedAt(departure, stop),
					stateOf(found.get(i) != null, i, lastChecked)));
		}
	}

	private static StopCheckin findCheckin(List<StopCheckin> checkins,
			Integer stopId) {
		return checkins.stream().filter(checkin -> Objects.equals(
				checkin.getStopId(), stopId)).findFirst().orElse(null);
	}

	/**
	 * Điểm tiếp theo là điểm đầu tiên sau điểm xa nhất đã check-in.
	 * @param checked Điểm đã check-in hay chưa
	 * @param index Vị trí của điểm
	 * @param lastChecked Vị trí điểm xa nhất đã check-in
	 * @return Trạng thái điểm dừng
	 */
	private static String stateOf(boolean checked, int index,
			int lastChecked) {
		if (checked) {
			return TripStop.STATE_DONE;
		}
		if (index < lastChecked) {
			return TripStop.STATE_MISSED;
		}
		return index == lastChecked + 1
				? TripStop.STATE_NEXT : TripStop.STATE_WAITING;
	}

	private static LocalDateTime plannedAt(Departure departure,
			TourStop stop) {
		if (departure.getStartAt() == null || stop.getPlannedTime() == null
				|| stop.getDayNumber() == null) {
			return null;
		}
		return departure.getStartAt().toLocalDate()
				.plusDays(stop.getDayNumber() - 1L)
				.atTime(stop.getPlannedTime());
	}

	public List<TripStop> getStops() {
		return stops;
	}

	/**
	 * @return Điểm tiếp theo, null nếu đã đi hết
	 */
	public TripStop getNextStop() {
		return stops.stream().filter(stop -> TripStop.STATE_NEXT.equals(
				stop.getState())).findFirst().orElse(null);
	}

	public int getStopCount() {
		return stops.size();
	}

	public int getCheckedCount() {
		return checkedCount;
	}

	/**
	 * @return Phần trăm tiến độ, làm tròn xuống
	 */
	public int getProgressPercent() {
		return stops.isEmpty() ? 0 : checkedCount * 100 / stops.size();
	}
}
