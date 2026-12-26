/* Quản lý sự kiện — hiệu ứng giao diện (lớp phủ AI, sao chép) */
(function () {
	'use strict';
	var timerId = null;
	var busyTimeout = null;

	function clientMessage(name, fallback) {
		var messages = document.getElementById('eventClientMessages');
		return messages && messages.getAttribute('data-' + name)
				|| fallback;
	}

	function aiMessages() {
		return [
			clientMessage('ai-reading', 'Đang đọc dữ liệu sự kiện...'),
			clientMessage('ai-sending', 'Đang gửi yêu cầu cho AI...'),
			clientMessage('ai-analyzing',
					'AI đang phân tích và soạn nội dung...'),
			clientMessage('ai-normalizing',
					'Đang kiểm tra và chuẩn hóa kết quả...'),
			clientMessage('ai-waiting', 'Sắp xong, cảm ơn bạn đã chờ...')
		];
	}

	function overlay() {
		var box = document.getElementById('evAiBusy');
		if (!box) {
			box = document.createElement('div');
			box.id = 'evAiBusy';
			box.className = 'ai-busy';
			box.setAttribute('role', 'status');
			box.setAttribute('aria-live', 'polite');
			box.innerHTML = '<div class="ai-orb"></div><div class="ai-busy-title"></div>'
					+ '<div class="ai-busy-step"></div>'
					+ '<div class="ai-busy-bar"><span></span></div>';
			document.body.appendChild(box);
		}
		return box;
	}

	window.EvAi = {
		start: function (label) {
			var box = overlay();
			var index = 0;
			var messages = aiMessages();
			var stepEl = box.querySelector('.ai-busy-step');

			box.querySelector('.ai-busy-title').textContent =
					clientMessage('ai-prefix', 'AI đang soạn: ')
					+ ' ' + (label
							|| clientMessage('ai-suggestion', 'gợi ý'));
			stepEl.textContent = messages[0];
			box.classList.add('on');
			window.clearInterval(timerId);
			timerId = window.setInterval(function () {
				index = Math.min(index + 1, messages.length - 1);
				stepEl.textContent = messages[index];
			}, 3000);
			window.clearTimeout(busyTimeout);
			busyTimeout = window.setTimeout(window.EvAi.stop, 160000);
		},
		stop: function () {
			var box = document.getElementById('evAiBusy');
			window.clearInterval(timerId);
			window.clearTimeout(busyTimeout);
			if (box) {
				box.classList.remove('on');
			}
		},
		copy: function (button) {
			var box = button.closest('.ai-item') || button.closest('.ai-result');
			var source = box && (box.querySelector('.ai-detail')
					|| box.querySelector('.ai-summary'));
			var text = source ? source.textContent : '';
			var done = function () {
				var old = button.textContent;
				button.textContent = clientMessage('copied', 'Đã chép');
				window.setTimeout(function () { button.textContent = old; }, 1500);
			};
			if (navigator.clipboard && navigator.clipboard.writeText) {
				navigator.clipboard.writeText(text).then(done);
			} else {
				var area = document.createElement('textarea');
				area.value = text;
				document.body.appendChild(area);
				area.select();
				document.execCommand('copy');
				document.body.removeChild(area);
				done();
			}
		}
	};

	var venueMap = null;
	var venueMapContainer = null;
	var venueMarker = null;

	window.EventVenueMap = {
		refresh: function () {
			window.setTimeout(function () {
				var container = document.getElementById('eventVenueMap');
				var latitude = container
						? Number(container.getAttribute('data-latitude')) : NaN;
				var longitude = container
						? Number(container.getAttribute('data-longitude')) : NaN;
				var point = [latitude, longitude];

				if (!container) {
					return;
				}
				if (!window.L) {
					container.textContent =
							clientMessage('map-unavailable',
							'Không tải được bản đồ. Hãy kiểm tra kết nối Internet.');
					return;
				}
				if (!isFinite(latitude) || !isFinite(longitude)
						|| Math.abs(latitude) > 90
						|| Math.abs(longitude) > 180) {
					container.textContent =
							clientMessage('map-coordinates-invalid',
							'Tọa độ địa điểm không hợp lệ để hiển thị bản đồ.');
					return;
				}
				if (venueMap && venueMapContainer !== container) {
					venueMap.remove();
					venueMap = null;
					venueMapContainer = null;
					venueMarker = null;
				}
				if (!venueMap) {
					venueMap = window.L.map(container, {
						scrollWheelZoom: true
					});
					window.L.tileLayer(
							'https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',
							{
								maxZoom: 19,
								attribution: '&copy; <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noopener noreferrer">OpenStreetMap contributors</a>'
							}).addTo(venueMap);
					venueMarker = window.L.marker(point, {
						title: clientMessage('map-title', 'Địa điểm sự kiện')
					}).addTo(venueMap);
					venueMapContainer = container;
				} else {
					venueMarker.setLatLng(point);
				}
				venueMap.setView(point, 16);
				window.setTimeout(function () {
					if (venueMap) {
						venueMap.invalidateSize();
					}
				}, 150);
			}, 100);
		}
	};

	function updateCountdowns() {
		function unit(name, value) {
			return value + ' ' + clientMessage('countdown-' + name,
					name);
		}
		document.querySelectorAll('.live-countdown[data-seconds]').forEach(
				function (element) {
			var seconds = Number(element.getAttribute('data-seconds'));
			if (!isFinite(seconds) || seconds < 0) {
				element.textContent = clientMessage('countdown-unknown',
						'Không xác định');
				return;
			}
			var days = Math.floor(seconds / 86400);
			var hours = Math.floor((seconds % 86400) / 3600);
			var minutes = Math.floor((seconds % 3600) / 60);
			var remainingSeconds = seconds % 60;
			if (days > 0) {
				element.textContent = unit(days === 1 ? 'day' : 'days', days)
						+ ' ' + unit(hours === 1 ? 'hour' : 'hours', hours);
			} else {
				element.textContent = unit(hours === 1 ? 'hour' : 'hours', hours)
						+ ' ' + unit(minutes === 1 ? 'minute' : 'minutes',
								minutes)
						+ ' ' + unit(remainingSeconds === 1 ? 'second'
								: 'seconds', remainingSeconds);
			}
			element.setAttribute('data-seconds', Math.max(0, seconds - 1));
		});
	}

	window.setInterval(updateCountdowns, 1000);
	document.addEventListener('DOMContentLoaded', updateCountdowns);
	if (window.jQuery) {
		window.jQuery(document).on('pfAjaxComplete', updateCountdowns);
	}
})();
