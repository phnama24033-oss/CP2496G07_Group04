/* [LIÊN KẾT CHỨC NĂNG - LOAN] Cảnh báo trước khi gửi GPS check-in. */
(function (global) {
	"use strict";

	var warningThresholdMeters = 500;

	function coordinateFrom(params, name) {
		var i;
		if (!params || typeof params.length !== "number") {
			return null;
		}
		for (i = 0; i < params.length; i++) {
			if (params[i] && params[i].name === name) {
				return Number(params[i].value);
			}
		}
		return null;
	}

	function currentStopId(commandName) {
		var input;
		var overdueTarget;
		if (commandName === "checkInOverdueStop") {
			overdueTarget = document.getElementById("overdueCheckinTarget");
			return overdueTarget ? overdueTarget.getAttribute("data-stop-id") : "";
		}
		input = document.getElementById("fieldForm:stop_input");
		return input ? input.value : "";
	}

	function findStop(stopId) {
		var map = document.querySelector(".tour-live-map[data-map]");
		var data;
		var i;
		if (!map || !stopId) {
			return null;
		}
		try {
			data = JSON.parse(map.getAttribute("data-map"));
		} catch (error) {
			return null;
		}
		if (!data || !data.stops) {
			return null;
		}
		for (i = 0; i < data.stops.length; i++) {
			if (String(data.stops[i].stopId) === String(stopId)) {
				return data.stops[i];
			}
		}
		return null;
	}

	function distanceMeters(latitude, longitude, stop) {
		var radians = Math.PI / 180;
		var lat1 = latitude * radians;
		var lat2 = Number(stop.lat) * radians;
		var deltaLat = (Number(stop.lat) - latitude) * radians;
		var deltaLng = (Number(stop.lng) - longitude) * radians;
		var a = Math.sin(deltaLat / 2) * Math.sin(deltaLat / 2)
				+ Math.cos(lat1) * Math.cos(lat2)
				* Math.sin(deltaLng / 2) * Math.sin(deltaLng / 2);
		a = Math.max(0, Math.min(1, a));
		return 6371000 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
	}

	function shouldContinue(commandName, params) {
		var latitude = coordinateFrom(params, "latitude");
		var longitude = coordinateFrom(params, "longitude");
		var stop;
		var distance;
		if (latitude === null || longitude === null
				|| !isFinite(latitude) || !isFinite(longitude)
				|| Math.abs(latitude) > 90 || Math.abs(longitude) > 180) {
			return true;
		}
		stop = findStop(currentStopId(commandName));
		if (!stop || !isFinite(Number(stop.lat)) || !isFinite(Number(stop.lng))) {
			global.alert("Không thể kiểm tra khoảng cách vì điểm dừng chưa có tọa độ. Check-in vẫn sẽ tiếp tục.");
			return true;
		}
		distance = distanceMeters(latitude, longitude, stop);
		if (distance <= warningThresholdMeters) {
			return true;
		}
		return global.confirm("GPS cách điểm dừng khoảng "
				+ Math.ceil(distance) + " m, vượt ngưỡng "
				+ warningThresholdMeters + " m. Bạn vẫn muốn ghi nhận check-in?");
	}

	function wrapCommand(commandName) {
		var original = global[commandName];
		if (typeof original !== "function" || original.loanDistanceWarning) {
			return;
		}
		var wrapped = function (params) {
			if (!shouldContinue(commandName, params)) {
				return;
			}
			return original.apply(this, arguments);
		};
		wrapped.loanDistanceWarning = true;
		global[commandName] = wrapped;
	}

	wrapCommand("checkInStop");
	wrapCommand("checkInOverdueStop");
}(window));
