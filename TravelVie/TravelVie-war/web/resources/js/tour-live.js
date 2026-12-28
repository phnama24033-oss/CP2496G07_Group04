/* Bản đồ, sự kiện thời gian thực và gửi GPS tự động cho các trang chuyến. */
var TourLive = (function () {
	"use strict";

	var views = {};
	var maps = [];
	var refreshTimer = null;
	var retryDelay = 2000;

	function message(box, text) {
		var note = document.createElement("p");
		note.className = "tour-live-map-message";
		note.textContent = text;
		box.appendChild(note);
	}

	function stopLabel(stop) {
		var label = "Ngày " + stop.day + " · " + stop.order + ". " + stop.name;
		if (!stop.done) {
			return label + " (chưa đến)";
		}
		return label + (stop.delay > 10
				? " (đến trễ " + stop.delay + " phút)" : " (đã đến)");
	}

	// Tooltip của Leaflet nhận HTML nên phải đưa chữ vào qua textContent
	function textNode(text) {
		var node = document.createElement("span");
		node.textContent = text;
		return node;
	}

	function draw(box) {
		var data = JSON.parse(box.getAttribute("data-map"));
		var key = box.getAttribute("data-key");
		var bounds = [];
		var map = null;

		if (!window.L) {
			message(box, "Không tải được bản đồ. Hãy kiểm tra kết nối mạng.");
			return;
		}
		if (!data.stops.length && !data.track.length) {
			message(box, "Chưa có tọa độ điểm dừng hoặc vị trí GPS.");
			return;
		}
		map = L.map(box);
		L.tileLayer("https://tile.openstreetmap.org/{z}/{x}/{y}.png", {
			maxZoom: 19,
			// Chỉ gửi tên miền, không lộ mã chia sẻ trong đường dẫn trang
			referrerPolicy: "origin",
			attribution: "&copy; <a href=\"https://www.openstreetmap.org/copyright\">OpenStreetMap</a>"
		}).addTo(map);
		data.stops.forEach(function (stop) {
			bounds.push([stop.lat, stop.lng]);
			L.circleMarker([stop.lat, stop.lng], {
				radius: 8, weight: 2, color: "#ffffff", fillOpacity: 1,
				// Xám chưa đến, vàng đến trễ, xanh lá đúng giờ
				fillColor: !stop.done ? "#a3ada8"
						: (stop.delay > 10 ? "#e0a020" : "#2e9a63")
			}).addTo(map).bindTooltip(textNode(stopLabel(stop)));
		});
		if (data.track.length) {
			L.polyline(data.track, {color: "#287166", weight: 4}).addTo(map);
			L.circleMarker(data.track[data.track.length - 1], {
				radius: 9, weight: 4, color: "#287166",
				fillColor: "#ffffff", fillOpacity: 1
			}).addTo(map).bindTooltip(textNode("Vị trí mới nhất của đoàn"));
			bounds = bounds.concat(data.track);
		}
		if (views[key]) {
			map.setView(views[key].center, views[key].zoom);
		} else {
			map.fitBounds(bounds, {padding: [30, 30], maxZoom: 15});
		}
		// Giữ góc nhìn người xem đã chọn qua các lần làm mới
		map.on("dragend zoomend", function () {
			views[key] = {center: map.getCenter(), zoom: map.getZoom()};
		});
		maps.push({box: box, map: map});
	}

	function drawAll() {
		maps = maps.filter(function (item) {
			if (document.body.contains(item.box)) {
				return true;
			}
			item.map.remove();
			return false;
		});
		document.querySelectorAll(".tour-live-map:not([data-ready])")
				.forEach(function (box) {
					box.setAttribute("data-ready", "true");
					draw(box);
				});
	}

	function toast(title, content) {
		var stack = document.querySelector(".trip-toast-stack");
		var card = document.createElement("div");
		var heading = document.createElement("strong");
		var body = document.createElement("p");

		if (!stack) {
			stack = document.createElement("div");
			stack.className = "trip-toast-stack";
			stack.setAttribute("aria-live", "polite");
			document.body.appendChild(stack);
		}
		card.className = "trip-toast";
		heading.textContent = title;
		body.textContent = content;
		card.appendChild(heading);
		card.appendChild(body);
		stack.appendChild(card);
		window.setTimeout(function () { card.remove(); }, 8000);
	}

	// Gộp nhiều sự kiện sát nhau thành một lần làm mới
	function refresh() {
		window.clearTimeout(refreshTimer);
		refreshTimer = window.setTimeout(function () {
			if (typeof window.refreshTripPage === "function") {
				window.refreshTripPage();
			}
		}, 400);
	}

	function connect(config) {
		var shared = config.getAttribute("data-shared") === "true";
		var code = shared
				? new URLSearchParams(window.location.search).get("code") : null;
		var protocol = window.location.protocol === "https:" ? "wss://" : "ws://";
		var socket = null;
		var pingTimer = null;

		if (shared && !code) {
			return;
		}
		socket = new WebSocket(protocol + window.location.host
				+ config.getAttribute("data-context") + "/ws/trip");
		socket.onopen = function () {
			if (code) {
				socket.send(JSON.stringify({code: code}));
			}
			if (retryDelay > 2000) {
				// Vừa nối lại: có thể đã bỏ lỡ sự kiện
				refresh();
			}
			retryDelay = 2000;
			pingTimer = window.setInterval(function () {
				socket.send("{}");
			}, 25000);
		};
		socket.onmessage = function (event) {
			var data = JSON.parse(event.data);
			if (data.title) {
				toast(data.title, data.content);
			}
			// Trang không hiện vị trí thì bỏ qua sự kiện GPS cho đỡ tải
			if (data.type !== config.getAttribute("data-skip")) {
				refresh();
			}
		};
		socket.onclose = function (event) {
			window.clearInterval(pingTimer);
			if (event.code === 1008) {
				// Máy chủ từ chối quyền xem, không thử lại
				return;
			}
			retryDelay = Math.min(retryDelay * 2, 60000);
			window.setTimeout(function () { connect(config); }, retryDelay);
		};
	}

	function start() {
		var config = document.getElementById("tripLive");
		drawAll();
		if (window.jQuery) {
			window.jQuery(document).on("pfAjaxUpdated pfAjaxComplete", drawAll);
		}
		// Các lệnh global="false" không phát sự kiện trên nên theo dõi thêm DOM
		// (theo dõi body vì đổi ngôn ngữ thay toàn bộ nội dung trang)
		new MutationObserver(drawAll).observe(document.body,
				{childList: true, subtree: true});
		if (config && window.WebSocket) {
			connect(config);
		}
	}

	return {start: start, toast: toast};
}());

/* Liên hệ hướng dẫn viên. Điện thoại mở thẳng ứng dụng gọi và mail; máy tính
   thường không có ứng dụng đó nên sao chép số và mở trang soạn thư Gmail. */
var TourContact = (function () {
	"use strict";

	function isPhone() {
		return /Android|iPhone|iPad|iPod|Mobile/i.test(navigator.userAgent);
	}

	// Không dùng navigator.clipboard: lệnh đó có thể treo chờ cấp quyền và
	// không có khi mở trang qua http://địa-chỉ-LAN
	function copy(text) {
		var box = document.createElement("textarea");
		var done = false;
		box.value = text;
		box.style.position = "fixed";
		box.style.opacity = "0";
		document.body.appendChild(box);
		box.select();
		try {
			done = document.execCommand("copy");
		} catch (error) {
			done = false;
		}
		box.remove();
		return done;
	}

	function onClick(event) {
		var link = event.target.closest("a[data-contact]");
		var value = null;

		if (!link || isPhone()) {
			return;
		}
		event.preventDefault();
		value = link.getAttribute("data-value");
		if (link.getAttribute("data-contact") === "email") {
			window.open("https://mail.google.com/mail/?view=cm&fs=1&to="
					+ encodeURIComponent(value), "_blank", "noopener");
			return;
		}
		TourLive.toast(link.getAttribute(copy(value)
				? "data-title" : "data-fallback") + ": " + value,
				link.getAttribute("data-text"));
	}

	function start() {
		document.addEventListener("click", onClick);
	}

	return {start: start};
}());

var TourGps = (function () {
	"use strict";

	var SEND_INTERVAL = 20000;
	var OFF_KEY = "travelvie.gps.off";
	var watchId = null;
	var watchedTrip = null;
	var lastSentAt = 0;
	var stateText = "";

	function setState(text) {
		var label = document.getElementById("gpsState");
		stateText = text;
		if (label && label.textContent !== text) {
			label.textContent = text;
		}
	}

	// Hiện hướng dẫn xử lý lấy từ data-denied, data-insecure, data-offline
	function setHelp(name) {
		var help = document.getElementById("gpsHelp");
		if (help) {
			help.hidden = !name;
			help.textContent = name ? help.getAttribute("data-" + name) : "";
		}
	}

	function explain(error) {
		if (error.code !== error.PERMISSION_DENIED) {
			return false;
		}
		setHelp(window.isSecureContext ? "denied" : "insecure");
		return true;
	}

	function stop(text) {
		if (watchId !== null) {
			navigator.geolocation.clearWatch(watchId);
		}
		watchId = null;
		watchedTrip = null;
		setState(text);
	}

	function begin(trip) {
		if (!navigator.geolocation) {
			setState("Trình duyệt không hỗ trợ GPS.");
			return;
		}
		watchedTrip = trip;
		lastSentAt = 0;
		setHelp(null);
		setState("Đang chờ tín hiệu GPS…");
		watchId = navigator.geolocation.watchPosition(function (position) {
			var now = Date.now();
			if (now - lastSentAt < SEND_INTERVAL) {
				return;
			}
			lastSentAt = now;
			window.streamTourLocation([
				{name: "latitude", value: position.coords.latitude},
				{name: "longitude", value: position.coords.longitude}
			]);
		}, function (error) {
			if (explain(error)) {
				stop("Trình duyệt đang chặn quyền vị trí.");
				document.getElementById("gpsAuto").checked = false;
			} else {
				setState("Chưa bắt được GPS, đang thử lại…");
			}
		}, {enableHighAccuracy: true, maximumAge: 10000});
	}

	// Đồng bộ với trạng thái trang sau mỗi lần cập nhật AJAX
	function sync() {
		var marker = document.getElementById("gpsTrip");
		var box = document.getElementById("gpsAuto");
		var trip = marker ? marker.getAttribute("data-departure") : null;

		if (!marker || !box) {
			if (watchId !== null) {
				stop("");
			}
			return;
		}
		if (box.getAttribute("data-ready")) {
			return;
		}
		box.setAttribute("data-ready", "true");
		box.checked = window.localStorage.getItem(OFF_KEY) !== trip;
		box.addEventListener("change", function () {
			if (box.checked) {
				window.localStorage.removeItem(OFF_KEY);
				begin(trip);
			} else {
				window.localStorage.setItem(OFF_KEY, trip);
				stop("Đã tắt gửi GPS tự động.");
			}
		});
		if (watchId !== null && watchedTrip !== trip) {
			stop("");
		}
		if (box.checked && watchId === null) {
			begin(trip);
		} else {
			setState(stateText);
		}
	}

	function onSaved(args) {
		if (!args || args.gpsSaved === undefined) {
			// Mất mạng tạm thời: vẫn theo dõi, lần sau gửi tiếp
			setHelp("offline");
		} else if (args.gpsSaved) {
			setHelp(null);
			setState("Đã gửi lúc " + new Date().toLocaleTimeString("vi-VN"));
		} else {
			stop("Đã ngừng gửi GPS.");
		}
	}

	function start() {
		if (!document.getElementById("fieldForm")) {
			return;
		}
		sync();
		new MutationObserver(sync).observe(document.body,
				{childList: true, subtree: true});
	}

	return {start: start, onSaved: onSaved, explain: explain};
}());

document.addEventListener("DOMContentLoaded", function () {
	TourLive.start();
	TourContact.start();
	TourGps.start();
});
