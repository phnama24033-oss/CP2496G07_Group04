//--------------------------- MAIN ---------------------------//
//  Filename	:	TourMapData.java
//  Purpose		:	Du lieu ban do hanh trinh cho tour-live.js
//  Create date	:	23/12/2026
//  Author		:	Project Team
//  Version		:	1.0
//  Copyright	:	An Travel and Events

//--------------------------- EDIT ---------------------------//
//  Editor		:
//  Edit date	:
//  Content		:
//  ChangedSign	:
package com.antravel.tour.controller;

import com.antravel.entity.DmPlace;
import com.antravel.entity.StopCheckin;
import com.antravel.entity.TourStop;
import com.antravel.entity.TripLocation;
import jakarta.json.Json;
import jakarta.json.JsonArrayBuilder;
import jakarta.json.JsonObjectBuilder;
import java.util.List;
import java.util.Locale;

/**
 * Gom điểm dừng và đường GPS thành JSON để vẽ bản đồ.
 * @author Project Team
 */
final class TourMapData {

	private static final int MAX_TRACK_POINTS = 500;

	private final JsonArrayBuilder stops = Json.createArrayBuilder();

	/**
	 * Thêm một điểm dừng; địa điểm chưa có tọa độ được bỏ qua.
	 * @param stop Điểm dừng
	 * @param place Địa điểm
	 * @param checkin Check-in, null nếu chưa đến
	 */
	void addStop(TourStop stop, DmPlace place, StopCheckin checkin) {
		if (place == null || place.getLatitude() == null
				|| place.getLongitude() == null) {
			return;
		}
		JsonObjectBuilder item = Json.createObjectBuilder()
				.add("name", place.getPlaceName())
				.add("day", stop.getDayNumber())
				.add("order", stop.getStopOrder())
				.add("lat", place.getLatitude())
				.add("lng", place.getLongitude())
				.add("done", checkin != null);
		// [LIÊN KẾT CHỨC NĂNG - LOAN] Dùng stopId để đối chiếu GPS lúc check-in.
		if (stop.getStopId() != null) {
			item.add("stopId", stop.getStopId().intValue());
		}
		if (checkin != null && checkin.getDelayMinutes() != null) {
			item.add("delay", checkin.getDelayMinutes());
		}
		stops.add(item);
	}

	/**
	 * Tạo JSON hoàn chỉnh, giảm bớt điểm GPS khi đường đi quá dài.
	 * @param track Các vị trí theo thời gian
	 * @return Chuỗi JSON
	 */
	String toJson(List<TripLocation> track) {
		JsonArrayBuilder points = Json.createArrayBuilder();
		int step = Math.max(1, (track.size() + MAX_TRACK_POINTS - 1)
				/ MAX_TRACK_POINTS);

		for (int i = 0; i < track.size(); i++) {
			if (i % step == 0 || i == track.size() - 1) {
				points.add(Json.createArrayBuilder()
						.add(track.get(i).getLatitude())
						.add(track.get(i).getLongitude()));
			}
		}
		return Json.createObjectBuilder().add("stops", stops)
				.add("track", points).build().toString();
	}

	/**
	 * Tọa độ mới nhất để hiện dạng chữ.
	 * @param track Các vị trí theo thời gian
	 * @return Chuỗi tọa độ, null nếu chưa có GPS
	 */
	static String latestLabel(List<TripLocation> track) {
		if (track.isEmpty()) {
			return null;
		}
		TripLocation last = track.get(track.size() - 1);
		return String.format(Locale.ROOT, "%.5f, %.5f",
				last.getLatitude(), last.getLongitude());
	}
}
