//  Filename	:	package-map.js
//  Purpose	:	Chon vi tri goi su kien tren ban do
//  Create date	:	29/12/2026
//  Author	:	Project Team
//  Version	:	1.0
//  Copyright	:	An Travel and Events
//  ChangedSign	:	
function showPackageMap() {
	var box = document.getElementById('packageMap');
	if (!box || !window.L) {
		if (box) {
			box.textContent = 'Không tải được bản đồ. Kiểm tra Internet.';
		}
		return;
	}
	// Đã vẽ rồi thì thôi, tránh khởi tạo bản đồ hai lần
	if (box._leaflet_id) {
		return;
	}
	var lat = document.getElementById('form:latitude');
	var lng = document.getElementById('form:longitude');
	var saved = lat.value && lng.value;
	var point = saved ? [Number(lat.value), Number(lng.value)] : [16, 107];
	var map = L.map(box).setView(point, saved ? 15 : 5);
	var marker = null;

	L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
		maxZoom: 19,
		attribution: '&copy; OpenStreetMap contributors'
	}).addTo(map);

	var name = document.getElementById('form:locationName');
	var status = document.getElementById('mapStatus');
	var latest = 0;

	// Nominatim chỉ cho tra khi người dùng thao tác, không tra từng phím
	function lookup(path, done) {
		var ticket = ++latest;
		status.textContent = 'Đang tìm...';
		fetch('https://nominatim.openstreetmap.org/' + path
				+ '&format=jsonv2&accept-language=vi')
			.then(function (response) {
				if (!response.ok) {
					throw new Error(response.status);
				}
				return response.json();
			})
			.then(function (data) {
				if (ticket === latest) {
					status.textContent = '';
					done(data);
				}
			})
			.catch(function () {
				if (ticket === latest) {
					status.textContent = 'Không tra được địa chỉ, thử lại sau.';
				}
			});
	}

	function search() {
		var text = name.value.trim();
		if (!text) {
			return;
		}
		lookup('search?limit=1&q=' + encodeURIComponent(text), function (list) {
			if (!list.length) {
				status.textContent = 'Không tìm thấy. Hãy bấm lên bản đồ.';
				return;
			}
			var found = L.latLng(Number(list[0].lat), Number(list[0].lon));
			map.setView(found, 16);
			choose(found);
		});
	}

	function fillName(position) {
		lookup('reverse?lat=' + position.lat + '&lon=' + position.lng,
			function (data) {
				if (data.display_name) {
					name.value = data.display_name.slice(0, 255);
				}
			});
	}

	name.onchange = search;
	name.onkeydown = function (event) {
		if (event.key === 'Enter') {
			event.preventDefault();
			search();
		}
	};
	document.getElementById('findPlace').onclick = search;

	// Khung nổi mở xong mới có kích thước thật
	setTimeout(function () {
		map.invalidateSize();
	}, 400);

	function choose(position) {
		lat.value = position.lat.toFixed(6);
		lng.value = position.lng.toFixed(6);
		if (marker) {
			marker.setLatLng(position);
			return;
		}
		marker = L.marker(position, {draggable: true}).addTo(map);
		marker.on('dragend', function () {
			choose(marker.getLatLng());
			fillName(marker.getLatLng());
		});
	}

	if (saved) {
		choose(L.latLng(point[0], point[1]));
	}
	map.on('click', function (event) {
		var position = event.latlng.wrap();
		choose(position);
		fillName(position);
	});
}

/** Bản đồ chỉ xem trong khung thông tin gói. */
function showViewMap() {
	var box = document.getElementById('viewMap');
	if (!box || !window.L || box._leaflet_id) {
		return;
	}
	var point = [Number(box.dataset.lat), Number(box.dataset.lng)];
	var map = L.map(box).setView(point, 15);

	L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
		maxZoom: 19,
		attribution: '&copy; OpenStreetMap contributors'
	}).addTo(map);
	L.marker(point).addTo(map);
	setTimeout(function () {
		map.invalidateSize();
		map.setView(point, 15);
	}, 400);
}
