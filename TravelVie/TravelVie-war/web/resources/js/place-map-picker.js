(function (global) {
    // [BỔ SUNG CỦA LOAN - DANH MỤC ĐỊA ĐIỂM/KHÁCH SẠN]
    // Popup bản đồ là nguồn nhập chính cho vĩ độ và kinh độ.
    // Bấm bản đồ hoặc kéo ghim sẽ tự điền tọa độ vào form.
    'use strict';

    var map;
    var marker;
    var latitudeInputId = 'mainForm:latitude';
    var longitudeInputId = 'mainForm:longitude';

    function coordinate(inputId) {
        var input = document.getElementById(inputId);
        if (!input || !input.value.trim()) {
            return null;
        }

        var value = Number(input.value.trim().replace(',', '.'));
        return Number.isFinite(value) ? value : null;
    }

    function readCoordinates() {
        var latitude = coordinate(latitudeInputId);
        var longitude = coordinate(longitudeInputId);
        if (latitude === null || longitude === null
                || latitude < -90 || latitude > 90
                || longitude < -180 || longitude > 180) {
            return null;
        }
        return [latitude, longitude];
    }

    function writeCoordinates(position) {
        var latitude = position.lat.toFixed(6);
        var longitude = position.lng.toFixed(6);
        var latitudeInput = document.getElementById(latitudeInputId);
        var longitudeInput = document.getElementById(longitudeInputId);
        var coordinates = document.getElementById('placeMapCoordinates');

        latitudeInput.value = latitude;
        longitudeInput.value = longitude;
        latitudeInput.dispatchEvent(new Event('input', {bubbles: true}));
        longitudeInput.dispatchEvent(new Event('input', {bubbles: true}));
        if (coordinates) {
            coordinates.textContent = 'Đã chọn: vĩ độ ' + latitude
                    + ', kinh độ ' + longitude;
        }
    }

    function placeMarker(position) {
        if (marker) {
            marker.setLatLng(position);
        } else {
            marker = global.L.marker(position, {draggable: true}).addTo(map);
            marker.on('dragend', function (event) {
                writeCoordinates(event.target.getLatLng());
            });
        }
        writeCoordinates(position);
    }

    function openMap() {
        var status = document.getElementById('placeMapStatus');
        if (!global.L) {
            status.textContent = 'Không tải được bản đồ. Vui lòng kiểm tra kết nối Internet.';
            return;
        }
        status.textContent = '';

        if (!map) {
            map = global.L.map('placeMapCanvas').setView([16.0, 107.0], 6);
            global.L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
                maxZoom: 19,
                attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
            }).addTo(map);
            map.on('click', function (event) {
                placeMarker(event.latlng);
            });
        }

        global.setTimeout(function () {
            map.invalidateSize();
            var currentPosition = readCoordinates();
            if (currentPosition) {
                map.setView(currentPosition, 14);
                placeMarker(global.L.latLng(currentPosition[0], currentPosition[1]));
            } else {
                map.setView([16.0, 107.0], 6);
            }
            var coordinates = document.getElementById('placeMapCoordinates');
            var current = readCoordinates();
            if (coordinates) {
                coordinates.textContent = current
                        ? 'Đã chọn: vĩ độ ' + current[0].toFixed(6)
                                + ', kinh độ ' + current[1].toFixed(6)
                        : 'Chưa có vị trí. Bấm lên bản đồ để chọn.';
            }
        }, 100);
    }

    global.placeMapPicker = {
        open: openMap
    };
}(window));
