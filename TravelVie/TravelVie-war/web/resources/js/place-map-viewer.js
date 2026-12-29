(function (global) {
    'use strict';

    var map;
    var marker;
    var position;

    function parsePosition(latitude, longitude) {
        var lat = Number(String(latitude).replace(',', '.'));
        var lng = Number(String(longitude).replace(',', '.'));
        if (!Number.isFinite(lat) || !Number.isFinite(lng)
                || lat < -90 || lat > 90 || lng < -180 || lng > 180) {
            return null;
        }
        return [lat, lng];
    }

    function refresh() {
        var canvas = document.getElementById('placeLocationMapCanvas');
        var status = document.getElementById('placeLocationMapStatus');
        if (!canvas || !status || !position) {
            return;
        }
        if (!global.L) {
            status.textContent = status.getAttribute('data-map-error');
            return;
        }

        if (!map) {
            map = global.L.map(canvas, {scrollWheelZoom: true});
            global.L.tileLayer(
                    'https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',
                    {
                        maxZoom: 19,
                        attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap contributors</a>'
                    }).addTo(map);
            marker = global.L.marker(position).addTo(map);
        } else {
            marker.setLatLng(position);
        }

        map.setView(position, 15);
        global.setTimeout(function () {
            map.invalidateSize();
        }, 100);
        status.textContent = status.getAttribute('data-map-ready');
    }

    function open(latitude, longitude) {
        var status = document.getElementById('placeLocationMapStatus');
        var dialog = typeof global.PF === 'function'
                ? global.PF('placeLocationMapDialog') : null;
        position = parsePosition(latitude, longitude);
        if (!position) {
            if (status) {
                status.textContent = status.getAttribute('data-map-invalid');
            }
            if (dialog) {
                dialog.show();
            }
            return;
        }

        if (status) {
            status.textContent = status.getAttribute('data-map-ready');
        }
        if (dialog) {
            dialog.show();
        } else {
            refresh();
        }
    }

    function openDirections() {
        if (!position) {
            return;
        }
        var destination = encodeURIComponent(position[0] + ',' + position[1]);
        global.open(
                'https://www.google.com/maps/dir/?api=1&destination='
                        + destination,
                '_blank',
                'noopener,noreferrer');
    }

    global.placeMapViewer = {
        open: open,
        openDirections: openDirections,
        refresh: refresh
    };
}(window));
