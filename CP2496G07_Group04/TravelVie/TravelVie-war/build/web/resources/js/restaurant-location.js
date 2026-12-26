window.RestaurantLocation = (function () {
	"use strict";

	var map = null;
	var mapContainer = null;
	var selectedMarker = null;
	var resultMarkers = null;
	var defaultCenter = [16.0, 107.5];
	var previousResultSignature = null;

	function setStatus(message) {
		var status = document.getElementById("restaurantForm:locationStatus");
		if (status) {
			status.textContent = message;
		}
	}

	function locationError(error) {
		if (error && error.code === error.PERMISSION_DENIED) {
			setStatus("Bạn chưa cấp quyền truy cập vị trí.");
		} else if (error && error.code === error.TIMEOUT) {
			setStatus("Định vị quá thời gian chờ. Vui lòng thử lại.");
		} else {
			setStatus("Không xác định được vị trí thiết bị.");
		}
	}

	function useCurrentPosition() {
		if (!navigator.geolocation) {
			setStatus("Trình duyệt này không hỗ trợ định vị.");
			return;
		}

		setStatus("Đang yêu cầu quyền truy cập vị trí...");
		navigator.geolocation.getCurrentPosition(function (position) {
			var sendPosition = window.restaurantCurrentPosition;
			if (typeof sendPosition !== "function") {
				setStatus("Không thể gửi tọa độ về biểu mẫu. Hãy tải lại trang.");
				return;
			}
			sendPosition([
				{name: "latitude", value: position.coords.latitude},
				{name: "longitude", value: position.coords.longitude}
			]);
		}, locationError, {
			enableHighAccuracy: true,
			timeout: 12000,
			maximumAge: 0
		});
	}

	function readCoordinate(value, minimum, maximum) {
		var coordinate = Number(value);
		return isFinite(coordinate)
				&& coordinate >= minimum && coordinate <= maximum
				? coordinate : null;
	}

	function createPopup(result) {
		var popup = document.createElement("div");
		var copy = result.querySelector(".restaurant-place-result-copy");
		var title = copy ? copy.querySelector("strong") : null;
		var address = copy ? copy.querySelector("p") : null;
		var chooseButton = result.querySelector(
				".restaurant-select-place-button");
		var name = document.createElement("strong");
		name.textContent = title ? title.textContent : "Nhà hàng";
		popup.className = "restaurant-map-popup";
		popup.appendChild(name);

		if (address && address.textContent.trim()) {
			var addressText = document.createElement("p");
			addressText.textContent = address.textContent;
			popup.appendChild(addressText);
		}

		if (chooseButton) {
			var button = document.createElement("button");
			button.type = "button";
			button.textContent = "Chọn địa điểm";
			button.addEventListener("click", function () {
				chooseButton.click();
			});
			popup.appendChild(button);
		}
		return popup;
	}

	function setSelectedMarker(latitude, longitude, panToMarker) {
		var point = [latitude, longitude];
		if (selectedMarker) {
			selectedMarker.setLatLng(point);
		} else {
			selectedMarker = window.L.marker(point, {
				title: "Vị trí đã chọn",
				zIndexOffset: 1000
			}).addTo(map);
		}
		if (panToMarker) {
			map.setView(point, Math.max(map.getZoom(), 15));
		}
	}

	function updateResultMarkers(forceFit) {
		var results = document.querySelectorAll(
				".restaurant-place-result[data-latitude]");
		var bounds = [];
		var signature = [];
		resultMarkers.clearLayers();

		for (var i = 0; i < results.length; i++) {
			var result = results[i];
			var latitude = readCoordinate(
					result.getAttribute("data-latitude"), -90, 90);
			var longitude = readCoordinate(
					result.getAttribute("data-longitude"), -180, 180);
			if (latitude === null || longitude === null) {
				continue;
			}

			var marker = window.L.marker([latitude, longitude], {
				title: "Kết quả tìm kiếm " + (i + 1)
			}).addTo(resultMarkers);
			marker.bindPopup(createPopup(result));
			bounds.push([latitude, longitude]);
			var title = result.querySelector(
					".restaurant-place-result-copy > strong");
			signature.push(latitude + "," + longitude + ":"
					+ (title ? title.textContent : ""));
		}

		var currentSignature = signature.join("|");
		var resultsChanged = currentSignature !== previousResultSignature;
		previousResultSignature = currentSignature;
		if (!resultsChanged && !forceFit) {
			return;
		}
		if (bounds.length > 1) {
			map.fitBounds(bounds, {padding: [35, 35], maxZoom: 15});
		} else if (bounds.length === 1) {
			map.setView(bounds[0], 16);
		}
	}

	function initializeMap(container) {
		map = window.L.map(container, {
			scrollWheelZoom: true,
			zoomControl: false
		}).setView(defaultCenter, 5);
		mapContainer = container;
		window.L.control.zoom({position: "topright"}).addTo(map);
		window.L.tileLayer(
				"https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
					maxZoom: 19,
					attribution: '&copy; <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noopener noreferrer">OpenStreetMap contributors</a>'
				}).addTo(map);
		resultMarkers = window.L.layerGroup().addTo(map);
		map.on("click", function (event) {
			var latitude = event.latlng.lat;
			var longitude = event.latlng.lng;
			setSelectedMarker(latitude, longitude, false);
			var sendPosition = window.restaurantMapPosition;
			if (typeof sendPosition === "function") {
				sendPosition([
					{name: "latitude", value: latitude},
					{name: "longitude", value: longitude}
				]);
			} else {
				setStatus("Không thể gửi tọa độ về biểu mẫu. Hãy tải lại trang.");
			}
		});
	}

	function refreshMap(forceFit) {
		window.setTimeout(function () {
			var container = document.getElementById("restaurantLocationMap");
			if (!container) {
				if (map) {
					map.remove();
					map = null;
					mapContainer = null;
					selectedMarker = null;
					resultMarkers = null;
				}
				return;
			}
			if (!window.L) {
				container.textContent =
						"Không tải được bản đồ. Hãy kiểm tra kết nối Internet.";
				return;
			}
			if (map && mapContainer !== container) {
				map.remove();
				map = null;
				mapContainer = null;
				selectedMarker = null;
				resultMarkers = null;
			}
			if (!map) {
				initializeMap(container);
			} else {
				map.invalidateSize();
			}

			var latitude = readCoordinate(
					container.getAttribute("data-latitude"), -90, 90);
			var longitude = readCoordinate(
					container.getAttribute("data-longitude"), -180, 180);
			if (latitude !== null && longitude !== null) {
				setSelectedMarker(latitude, longitude, true);
			}
			updateResultMarkers(forceFit);
		}, 250);
	}

	return {
		useCurrentPosition: useCurrentPosition,
		refreshMap: refreshMap
	};
}());
