(function () {
	var root = document.getElementById('chatWidget');
	if (!root) { return; }
	var guest = root.dataset.role === 'GUEST';
	var staff = !guest && root.dataset.role !== 'CUSTOMER';
	var me = Number(root.dataset.user);
	var KEY = 'chat' + me;
	var socket, current = 0, delay = 1000, seen = {}, pending = null;
	var items = [], unread = {}, lastId = 0, waiting = null, tab = 'mine', prevWaiting = -1, muted = false;

	root.innerHTML =
		'<button type="button" class="cw-bubble" aria-label="Mở chat">'
		+ '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 4h16a2 2 0 012 2v9a2 2 0 01-2 2H10l-5 4v-4H4a2 2 0 01-2-2V6a2 2 0 012-2z"/></svg>'
		+ '<span class="cw-badge" hidden></span></button>'
		+ '<section class="cw-panel" hidden aria-label="Chat hỗ trợ">'
		+ '<div class="cw-grip" title="Kéo để đổi kích thước, bấm đúp để đặt lại"></div>'
		+ '<header><button type="button" class="cw-back" hidden aria-label="Quay lại">&#8249;</button>'
		+ '<div class="cw-head"><strong></strong><small></small></div>'
		+ '<button type="button" class="cw-take" hidden>Nhận</button>'
		+ '<button type="button" class="cw-sound" aria-label="Bật tắt âm báo" title="Bật/tắt âm báo">&#128276;</button>'
		+ '<button type="button" class="cw-x" aria-label="Thu nhỏ">&#215;</button></header>'
		+ '<nav class="cw-tabs" hidden><button type="button" data-tab="wait">Đang chờ</button>'
		+ '<button type="button" data-tab="mine">Của tôi</button>'
		+ '<button type="button" data-tab="closed">Đã đóng</button></nav>'
		+ '<ul class="cw-list" hidden></ul><div class="cw-msgs"></div>'
		+ '<form class="cw-guest" hidden><p>Để lại tên để điều hành viên hỗ trợ bạn.</p>'
		+ '<input name="name" required minlength="2" maxlength="50" placeholder="Tên của bạn">'
		+ '<input name="phone" type="tel" maxlength="15" pattern="\\+?[0-9]{9,14}"'
		+ ' placeholder="Số điện thoại (không bắt buộc)">'
		+ '<button type="submit">Bắt đầu chat</button></form>'
		+ '<div class="cw-login" hidden><a>Đăng nhập</a> để giữ lại cuộc trò chuyện này.</div>'
		+ '<div class="cw-claim" hidden><span></span><button type="button" data-save="yes">Lưu</button>'
		+ '<button type="button" data-save="no">Không</button></div>'
		+ '<div class="cw-typing" hidden>Đang nhập<i>...</i></div><div class="cw-quick" hidden></div>'
		+ '<div class="cw-input"><input type="file" accept="image/jpeg,image/png" hidden>'
		+ '<button type="button" class="cw-tool cw-photo" aria-label="Gửi ảnh" title="Gửi ảnh">&#128247;</button>'
		+ '<button type="button" class="cw-tool cw-place" aria-label="Gửi vị trí" title="Gửi vị trí">&#128205;</button>'
		+ '<textarea rows="1" maxlength="2000" placeholder="Nhập tin nhắn..."></textarea>'
		+ '<button type="button" class="cw-send" aria-label="Gửi">&#10148;</button></div></section>'
		+ '<div class="cw-map-modal" hidden role="dialog" aria-modal="true"'
		+ ' aria-label="Bản đồ vị trí đã chia sẻ"><div class="cw-map-card">'
		+ '<div class="cw-map-head"><strong>Vị trí đã chia sẻ</strong>'
		+ '<button type="button" class="cw-map-close" aria-label="Đóng">&#215;</button></div>'
		+ '<div class="cw-map-canvas" aria-label="Bản đồ"></div>'
		+ '<div class="cw-map-actions"><button type="button" class="cw-map-route">'
		+ 'Chỉ đường từ vị trí hiện tại</button>'
		+ '<p class="cw-map-status" role="status" aria-live="polite"></p>'
		+ '<p class="cw-map-summary" hidden></p><ol class="cw-map-steps" hidden></ol>'
		+ '<small>Để tính tuyến, vị trí GPS hiện tại và điểm đến sẽ được gửi tới '
		+ 'dịch vụ định tuyến OSRM.</small></div></div></div>';

	var q = function (s) { return root.querySelector(s); };
	var bubble = q('.cw-bubble'), panel = q('.cw-panel'), box = q('.cw-msgs');
	var list = q('.cw-list'), input = q('textarea'), inputRow = q('.cw-input');
	var title = q('.cw-head strong'), sub = q('.cw-head small');
	var mapModal = q('.cw-map-modal'), mapCanvas = q('.cw-map-canvas');
	var mapStatus = q('.cw-map-status'), mapRouteButton = q('.cw-map-route');
	var mapSummary = q('.cw-map-summary'), mapSteps = q('.cw-map-steps');
	var destinationPoint = null, mapInstance = null, destinationMarker = null;
	var viewerMarker = null, routeLayer = null, leafletPromise = null;
	var routeRequestId = 0;
	title.textContent = staff ? 'Khách cần hỗ trợ' : 'Điều hành An Travel';

	function load(name) {
		try { return localStorage.getItem(KEY + name); } catch (e) { return null; }
	}
	function save(name, value) {
		try { localStorage.setItem(KEY + name, value); } catch (e) { /* bỏ qua */ }
	}
	function status(text) { sub.textContent = text; }

	function send(data) {
		if (!socket || socket.readyState !== WebSocket.OPEN) {
			status('Mất kết nối, đang thử lại...');
			return false;
		}
		socket.send(JSON.stringify(data));
		return true;
	}

	function badge() {
		var n = Object.keys(unread).reduce(function (s, k) { return s + unread[k]; }, 0);
		if (staff) {
			n += items.filter(function (i) { return i.waiting; }).length;
		}
		q('.cw-badge').textContent = n > 99 ? '99+' : n;
		q('.cw-badge').hidden = n === 0;
	}

	/* Âm báo và nhấp nháy tiêu đề tab */
	var audio = null, flashTimer = null, baseTitle = document.title;
	muted = load('mute') === '1';
	q('.cw-sound').textContent = muted ? '\uD83D\uDD15' : '\uD83D\uDD14';

	function unlock() {
		try {
			audio = audio || new (window.AudioContext || window.webkitAudioContext)();
			if (audio.state === 'suspended') { audio.resume(); }
		} catch (e) { audio = null; }
	}
	document.addEventListener('pointerdown', unlock);
	document.addEventListener('keydown', unlock);

	function beep() {
		if (muted || !audio || audio.state !== 'running') { return; }
		var osc = audio.createOscillator(), gain = audio.createGain();
		osc.frequency.value = 880;
		gain.gain.setValueAtTime(0.15, audio.currentTime);
		gain.gain.exponentialRampToValueAtTime(0.001, audio.currentTime + 0.35);
		osc.connect(gain);
		gain.connect(audio.destination);
		osc.start();
		osc.stop(audio.currentTime + 0.35);
	}

	function alertUser(text) {
		beep();
		if (flashTimer) { return; }
		var on = false;
		flashTimer = setInterval(function () {
			on = !on;
			document.title = on ? '\uD83D\uDCAC ' + text : baseTitle;
		}, 1000);
	}

	function stopFlash() {
		if (flashTimer && !document.hidden && !panel.hidden) {
			clearInterval(flashTimer);
			flashTimer = null;
			document.title = baseTitle;
		}
	}

	/* "Đang nhập..." */
	var typing = q('.cw-typing'), typingTimer = null, lastTyping = 0;
	function showTyping() {
		typing.textContent = '';
		typing.appendChild(document.createTextNode(
				(staff ? 'Khách' : 'Điều hành viên') + ' đang nhập'));
		var dots = document.createElement('i');
		dots.textContent = '...';
		typing.appendChild(dots);
		typing.hidden = false;
		box.scrollTop = box.scrollHeight;
		clearTimeout(typingTimer);
		typingTimer = setTimeout(function () { typing.hidden = true; }, 3500);
	}

	function markRead() {
		stopFlash();
		if (panel.hidden || (staff && !current)) { return; }
		if (staff) { delete unread[current]; } else { unread = {}; }
		if (!staff) { save('read', lastId); }
		badge();
	}

	/* Bố cục: nhân viên có 2 màn là danh sách và hội thoại */
	function view() {
		if (guest) {
			// Chưa có phiên thì hiện biểu mẫu; khách vãng lai chỉ gửi chữ
			q('.cw-guest').hidden = !!current;
			q('.cw-login').hidden = !current;
			box.hidden = !current && !box.childElementCount;
			inputRow.hidden = !current;
			q('.cw-photo').hidden = true;
			q('.cw-place').hidden = true;
			input.maxLength = 500;
			q('.cw-tabs').hidden = true;
			list.hidden = true;
			q('.cw-back').hidden = true;
			q('.cw-take').hidden = true;
			q('.cw-quick').hidden = true;
			return;
		}
		var inList = staff && !current;
		var item = items.filter(function (i) { return i.requestId === current; })[0];
		list.hidden = !inList;
		q('.cw-tabs').hidden = !inList;
		box.hidden = inList;
		inputRow.hidden = staff && (!item || !item.mine);
		q('.cw-back').hidden = !staff || !current;
		var canTake = !!item && !item.closed && !item.mine
				&& (item.waiting || root.dataset.role === 'ADMIN');
		q('.cw-take').hidden = !canTake;
		q('.cw-take').textContent = item && item.waiting ? 'Nhận' : 'Nhận lại';
		q('.cw-quick').hidden = !(item && item.mine);
		if (staff) {
			title.textContent = item ? item.name : 'Khách cần hỗ trợ';
		}
	}

	function divider(text) {
		var line = document.createElement('p');
		line.className = 'cw-day';
		line.textContent = text;
		box.appendChild(line);
	}

	function parseLocation(value) {
		var parts = String(value || '').split(',');
		var latitude = parts.length === 2 ? Number(parts[0]) : NaN;
		var longitude = parts.length === 2 ? Number(parts[1]) : NaN;

		return isFinite(latitude) && isFinite(longitude)
				&& Math.abs(latitude) <= 90 && Math.abs(longitude) <= 180
				? [latitude, longitude] : null;
	}

	function loadLeaflet() {
		if (window.L) { return Promise.resolve(); }
		if (leafletPromise) { return leafletPromise; }
		leafletPromise = new Promise(function (resolve, reject) {
			var stylesheet = document.querySelector(
					'link[data-cw-leaflet="css"]');
			var script = document.createElement('script');

			if (!stylesheet) {
				stylesheet = document.createElement('link');
				stylesheet.rel = 'stylesheet';
				stylesheet.href =
						'https://unpkg.com/leaflet@1.9.4/dist/leaflet.css';
				stylesheet.integrity =
						'sha256-p4NxAoJBhIIN+hmNHrzRCf9tD/miZyoHS5obTRR9BMY=';
				stylesheet.crossOrigin = '';
				stylesheet.dataset.cwLeaflet = 'css';
				document.head.appendChild(stylesheet);
			}
			script.src = 'https://unpkg.com/leaflet@1.9.4/dist/leaflet.js';
			script.integrity =
					'sha256-20nQCchB9co0qIjJZRGuk2/Z9VM+kNiyxNV1lvTlZBo=';
			script.crossOrigin = '';
			script.onload = function () {
				if (window.L) { resolve(); } else { reject(new Error()); }
			};
			script.onerror = function () { reject(new Error()); };
			document.head.appendChild(script);
		});
		return leafletPromise;
	}

	function clearRoute() {
		if (routeLayer && mapInstance) { mapInstance.removeLayer(routeLayer); }
		if (viewerMarker && mapInstance) {
			mapInstance.removeLayer(viewerMarker);
		}
		routeLayer = null;
		viewerMarker = null;
		mapSummary.hidden = true;
		mapSummary.textContent = '';
		mapSteps.hidden = true;
		mapSteps.textContent = '';
	}

	function showLocation(value) {
		routeRequestId++;
		destinationPoint = parseLocation(value);
		mapModal.hidden = false;
		mapCanvas.hidden = !destinationPoint;
		mapStatus.textContent = destinationPoint
				? 'Đang tải bản đồ...' : 'Tọa độ vị trí không hợp lệ.';
		mapRouteButton.disabled = !destinationPoint;
		clearRoute();
		q('.cw-map-close').focus();
		if (!destinationPoint) { return; }

		loadLeaflet().then(function () {
			if (!mapInstance) {
				mapInstance = window.L.map(mapCanvas, {
					scrollWheelZoom: true
				});
				window.L.tileLayer(
						'https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',
						{
							maxZoom: 19,
							attribution: '&copy; <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noopener noreferrer">OpenStreetMap contributors</a>'
						}).addTo(mapInstance);
			}
			if (destinationMarker) {
				mapInstance.removeLayer(destinationMarker);
			}
			destinationMarker = window.L.marker(destinationPoint)
					.addTo(mapInstance).bindPopup('Vị trí đã chia sẻ');
			mapInstance.setView(destinationPoint, 15);
			window.setTimeout(function () {
				mapInstance.invalidateSize();
			}, 100);
			mapStatus.textContent = 'Đang xem vị trí đã chia sẻ.';
		}).catch(function () {
			leafletPromise = null;
			mapStatus.textContent =
					'Không tải được bản đồ. Hãy kiểm tra kết nối Internet rồi thử lại.';
		});
	}

	function distanceText(meters) {
		return meters >= 1000 ? (meters / 1000).toFixed(1) + ' km'
				: Math.round(meters) + ' m';
	}

	function maneuverText(step) {
		var maneuver = step.maneuver || {};
		var labels = {
			depart: 'Bắt đầu di chuyển',
			arrive: 'Đến nơi',
			turn: 'Rẽ',
			'new name': 'Tiếp tục',
			merge: 'Nhập vào đường',
			'on ramp': 'Đi vào đường dẫn',
			'off ramp': 'Ra khỏi đường dẫn',
			fork: 'Chọn nhánh',
			'end of road': 'Đến cuối đường',
			continue: 'Đi thẳng',
			roundabout: 'Đi vào vòng xuyến',
			rotary: 'Đi vào vòng xuyến',
			'roundabout turn': 'Qua vòng xuyến',
			notification: 'Tiếp tục'
		};
		var modifiers = {
			left: 'trái',
			right: 'phải',
			straight: 'thẳng',
			'slight left': 'chếch trái',
			'slight right': 'chếch phải',
			'sharp left': 'gắt trái',
			'sharp right': 'gắt phải',
			uturn: 'quay đầu'
		};
		var label = labels[maneuver.type] || 'Tiếp tục';
		var modifier = modifiers[maneuver.modifier];

		if (modifier && maneuver.type !== 'arrive'
				&& maneuver.type !== 'depart') {
			label += ' ' + modifier;
		}
		if (step.name) { label += ' theo ' + step.name; }
		if (step.distance > 0) {
			label += ' (' + distanceText(step.distance) + ')';
		}
		return label;
	}

	function routeToLocation() {
		if (!destinationPoint) { return; }
		var destination = destinationPoint;
		var requestId = ++routeRequestId;
		if (!navigator.geolocation) {
			mapStatus.textContent = 'Trình duyệt không hỗ trợ lấy vị trí hiện tại.';
			return;
		}
		mapRouteButton.disabled = true;
		mapStatus.textContent = 'Đang lấy vị trí hiện tại...';
		navigator.geolocation.getCurrentPosition(function (position) {
			if (requestId !== routeRequestId || mapModal.hidden) { return; }
			var origin = [position.coords.latitude, position.coords.longitude];
			var url = 'https://router.project-osrm.org/route/v1/driving/'
					+ origin[1] + ',' + origin[0] + ';'
					+ destination[1] + ',' + destination[0]
					+ '?overview=full&geometries=geojson&steps=true';

			mapStatus.textContent = 'Đang tính đường đi...';
			fetch(url, {headers: {'Accept': 'application/json'}})
				.then(function (response) {
					if (!response.ok) { throw new Error(); }
					return response.json();
				})
				.then(function (data) {
					var route = data.routes && data.routes[0];
					var steps;

					if (requestId !== routeRequestId || mapModal.hidden) { return; }
					if (data.code !== 'Ok' || !route || !route.geometry) {
						throw new Error();
					}
					clearRoute();
					viewerMarker = window.L.marker(origin)
							.addTo(mapInstance).bindPopup('Vị trí hiện tại');
					routeLayer = window.L.geoJSON(route.geometry, {
						style: {color: '#087f8c', weight: 6, opacity: 0.85}
					}).addTo(mapInstance);
					mapInstance.fitBounds(routeLayer.getBounds(), {
						padding: [24, 24]
					});
					mapSummary.textContent = 'Đường đi khoảng '
							+ distanceText(route.distance) + ' · '
							+ Math.max(1, Math.round(route.duration / 60))
							+ ' phút lái xe.';
					mapSummary.hidden = false;
					mapSteps.textContent = '';
					steps = route.legs && route.legs[0]
							? route.legs[0].steps : [];
					steps.forEach(function (step) {
						var item = document.createElement('li');
						item.textContent = maneuverText(step);
						mapSteps.appendChild(item);
					});
					mapSteps.hidden = !steps.length;
					mapStatus.textContent = 'Đã tìm thấy đường đi.';
				})
				.catch(function () {
					if (requestId !== routeRequestId || mapModal.hidden) { return; }
					mapStatus.textContent =
							'Không tính được tuyến đường. Hãy thử lại hoặc kiểm tra kết nối.';
				})
				.then(function () {
					if (requestId === routeRequestId) {
						mapRouteButton.disabled = false;
					}
				});
		}, function (error) {
			if (requestId !== routeRequestId || mapModal.hidden) { return; }
			mapRouteButton.disabled = false;
			mapStatus.textContent = error.code === 1
					? 'Bạn chưa cấp quyền vị trí. Hãy cho phép trình duyệt truy cập vị trí để chỉ đường.'
					: 'Không lấy được vị trí hiện tại. Hãy thử lại ở nơi có tín hiệu GPS.';
		}, {enableHighAccuracy: true, timeout: 15000, maximumAge: 60000});
	}

	var BOT_PREFIX = 'Trả lời tự động: ';
	var ROBOT = '<svg class="cw-robot" viewBox="0 0 32 32" role="img"'
		+ ' aria-label="Trả lời tự động"><title>Trả lời tự động</title>'
		+ '<path d="M16 8V4" stroke="#0b6672" stroke-width="2"/>'
		+ '<circle cx="16" cy="3.5" r="2.5" fill="#ffb347"/>'
		+ '<rect x="1" y="15" width="4" height="8" rx="2" fill="#12909a"/>'
		+ '<rect x="27" y="15" width="4" height="8" rx="2" fill="#12909a"/>'
		+ '<rect x="4" y="8" width="24" height="21" rx="9" fill="#12909a"/>'
		+ '<rect x="7" y="12" width="18" height="13" rx="6" fill="#e8fbfc"/>'
		+ '<circle cx="12" cy="17.5" r="2.2" fill="#06323d"/>'
		+ '<circle cx="20" cy="17.5" r="2.2" fill="#06323d"/>'
		+ '<circle cx="12.7" cy="16.8" r=".7" fill="#fff"/>'
		+ '<circle cx="20.7" cy="16.8" r=".7" fill="#fff"/>'
		+ '<circle cx="9.3" cy="21" r="1.4" fill="#ff9aa2"/>'
		+ '<circle cx="22.7" cy="21" r="1.4" fill="#ff9aa2"/>'
		+ '<path d="M13.5 21q2.5 2.3 5 0" fill="none" stroke="#06323d"'
		+ ' stroke-width="1.3" stroke-linecap="round"/></svg>';

	function append(m) {
		if (seen[m.id]) { return; }
		seen[m.id] = true;
		lastId = Math.max(lastId, m.id);
		var day = m.sentAt.substring(0, 10);
		if (box.dataset.day !== day) {
			box.dataset.day = day;
			divider(day.split('-').reverse().join('/'));
		}
		if (box.dataset.chat && box.dataset.chat !== String(m.requestId)) {
			divider('Phiên hỗ trợ mới');
		}
		box.dataset.chat = m.requestId;
		var row = document.createElement('div');
		row.className = 'cw-msg' + (m.senderId === me ? ' me' : '');
		if (m.messageType === 'IMAGE') {
			var image = document.createElement('img');
			image.src = root.dataset.context + '/chat-image?id=' + m.id;
			image.alt = 'Ảnh đã gửi';
			image.onload = function () { box.scrollTop = box.scrollHeight; };
			row.appendChild(link(image.src, image));
		} else if (m.messageType === 'LOCATION') {
			var locationButton = document.createElement('button');
			locationButton.type = 'button';
			locationButton.className = 'cw-location-link';
			locationButton.textContent = '\uD83D\uDCCD Xem vị trí và chỉ đường';
			locationButton.onclick = function () {
				showLocation(m.content);
			};
			row.appendChild(locationButton);
		} else if (m.senderId !== me && m.content.indexOf(BOT_PREFIX) === 0) {
			// Tin tự động: thay chữ đầu câu bằng hình robot
			row.innerHTML = ROBOT;
			row.appendChild(document.createTextNode(
					m.content.substring(BOT_PREFIX.length)));
		} else {
			row.textContent = m.content;
		}
		var time = document.createElement('time');
		time.textContent = m.sentAt.substring(11, 16);
		row.appendChild(time);
		box.appendChild(row);
		box.scrollTop = box.scrollHeight;
		if (m.senderId === me && m.content === pending) {
			if (input.value.trim() === pending) { input.value = ''; }
			pending = null;
		}
	}

	function link(url, child) {
		var a = document.createElement('a');
		a.href = url;
		a.target = '_blank';
		a.rel = 'noopener';
		a.appendChild(child);
		return a;
	}

	function clearBox() {
		box.textContent = '';
		box.dataset.day = '';
		box.dataset.chat = '';
		seen = {};
	}

	function select(id) {
		current = id;
		clearBox();
		view();
		if (id) { send({type: 'history', requestId: id}); }
	}

	function renderList() {
		list.textContent = '';
		var shown = items.filter(function (i) {
			return tab === 'closed' ? i.closed
					: tab === 'wait' ? i.waiting : !i.closed && !i.waiting;
		});
		root.querySelectorAll('.cw-tabs button').forEach(function (b) {
			b.className = b.dataset.tab === tab ? 'active' : '';
		});
		if (!shown.length) {
			list.innerHTML = '<li class="cw-empty">Chưa có cuộc chat nào.</li>';
		}
		shown.forEach(function (i) {
			var li = document.createElement('li');
			li.className = i.sos ? 'sos' : '';
			var button = document.createElement('button');
			button.type = 'button';
			button.textContent = (i.sos ? '\uD83D\uDEA8 SOS - ' : '') + i.name;
			var note = document.createElement('small');
			note.textContent = i.closed ? 'Đã kết thúc' : i.waiting ? 'Đang chờ nhận'
					: unread[i.requestId] ? unread[i.requestId] + ' tin mới'
					: i.mine ? 'Bạn phụ trách' : 'Người khác phụ trách';
			button.appendChild(note);
			button.onclick = function () { select(i.requestId); };
			li.appendChild(button);
			list.appendChild(li);
		});
	}

	function receive(event) {
		var data = JSON.parse(event.data);
		if (data.type === 'list') {
			items = data.items;
			var waitingNow = items.filter(function (i) { return i.waiting; }).length;
			if (staff && prevWaiting >= 0 && waitingNow > prevWaiting) {
				alertUser('Có khách đang chờ');
			}
			prevWaiting = waitingNow;
			if (staff && current && !items.some(function (i) {
				return i.requestId === current;
			})) {
				current = 0;
				clearBox();
			}
			renderList();
			view();
		} else if (data.type === 'error') {
			status(data.text);
		} else if (data.type === 'state') {
			current = data.requestId;
			if (guest) { me = data.me; }
			status(data.assigned ? 'Đã kết nối với điều hành viên'
					: 'Đang chờ điều hành viên, bạn cứ để lại tin');
			view();
			if (waiting) {
				var action = waiting;
				waiting = null;
				action(current);
			}
		} else if (data.type === 'history') {
			if (staff && data.requestId !== current) { return; }
			clearBox();
			data.messages.forEach(append);
			if (!staff) {
				var read = Number(load('read') || 0);
				unread[data.requestId] = data.messages.filter(function (m) {
					return m.senderId !== me && m.id > read;
				}).length;
			}
			markRead();
		} else if (data.type === 'typing') {
			if (data.requestId === current) { showTyping(); }
		} else if (data.type === 'message') {
			if (data.requestId === current) { append(data.message); }
			if (data.message.senderId !== me) { typing.hidden = true; }
			if (data.message.senderId !== me && (panel.hidden || document.hidden
					|| data.requestId !== current)) {
				alertUser('Tin nhắn mới');
			}
			if (data.message.senderId !== me
					&& (panel.hidden || data.requestId !== current)) {
				unread[data.requestId] = (unread[data.requestId] || 0) + 1;
				renderList();
			}
			markRead();
		} else if (data.requestId === current) {
			if (data.type === 'assigned') {
				status('Điều hành viên đã tham gia');
			} else if (data.type === 'queued' && !staff) {
				status('Đang chuyển bạn đến điều hành viên khác...');
			} else if (data.type === 'closed' && !staff) {
				current = 0;
				status('Cứ nhắn tiếp nếu bạn cần hỗ trợ thêm');
				divider('Cuộc hỗ trợ đã kết thúc');
				box.scrollTop = box.scrollHeight;
				if (guest) { view(); }
			}
		}
		badge();
	}

	/* Khách chưa có phiên mở thì tạo phiên rồi mới gửi */
	function withChat(action) {
		if (current) {
			action(current);
		} else if (!staff && !guest) {
			waiting = action;
			if (!send({type: 'open'})) { waiting = null; }
		}
	}

	function connect() {
		var protocol = location.protocol === 'https:' ? 'wss://' : 'ws://';
		socket = new WebSocket(protocol + location.host
				+ root.dataset.context + '/ws/chat');
		socket.onopen = function () {
			delay = 1000;
			waiting = null;
			if (!staff) { current = 0; }
			status(staff ? 'Đang trực tuyến' : 'Đã kết nối');
			if (staff && current) { send({type: 'history', requestId: current}); }
		};
		socket.onmessage = receive;
		socket.onclose = function (event) {
			if (guest) {
				// HttpSession hết hạn: khôi phục từ cookie rồi nối lại
				setTimeout(resume, delay);
				delay = Math.min(delay * 2, 30000);
				return;
			}
			if (event.code === 1008) {
				status('Hết phiên, vui lòng đăng nhập lại');
				return;
			}
			status('Mất kết nối, đang thử lại...');
			setTimeout(connect, delay);
			delay = Math.min(delay * 2, 30000);
		};
	}

	q('.cw-login a').href = root.dataset.context + '/AC_Login.xhtml';

	/* Sau khi đăng nhập: hỏi có lưu cuộc trò chuyện vãng lai không */
	function askClaim() {
		guestCall({method: 'GET'}).then(function (text) {
			var lines = text.split('\n');
			if (lines[0] !== '1') { return; }
			q('.cw-claim span').textContent = 'Lưu cuộc trò chuyện vừa rồi (tên: '
					+ lines[1] + ') vào tài khoản của bạn?';
			q('.cw-claim').hidden = false;
			toggle(true);
		}).catch(function () { /* không hỏi được thì để lần tải trang sau */ });
	}

	root.querySelectorAll('.cw-claim button').forEach(function (b) {
		b.onclick = function () {
			var save = b.dataset.save;
			guestCall({method: 'POST', body: new URLSearchParams({save: save})})
				.then(function () {
					q('.cw-claim').hidden = true;
					if (save === 'yes') {
						clearBox();
						current = 0;
						reconnect();
					}
				})
				.catch(function (error) {
					status(error.message || 'Chưa lưu được, hãy thử lại');
				});
		};
	});

	/* Khách chưa đăng nhập */
	function guestCall(options) {
		options.headers = {'X-Chat': '1'};
		return fetch(root.dataset.context + '/guest-chat', options)
			.then(function (r) {
				return r.text().then(function (text) {
					if (!r.ok) {
						throw new Error(r.status === 403 ? '' : text);
					}
					return text;
				});
			});
	}

	function reconnect() {
		if (socket) {
			socket.onclose = null;
			socket.close();
		}
		connect();
	}

	function resume() {
		guestCall({method: 'GET'}).then(function (active) {
			if (active === '1') {
				reconnect();
			} else {
				current = 0;
				status('Nhập tên để bắt đầu');
				view();
			}
		}).catch(function () { status('Không kết nối được máy chủ'); });
	}

	q('.cw-guest').onsubmit = function (e) {
		e.preventDefault();
		var form = this;
		guestCall({method: 'POST',
			body: new URLSearchParams(new FormData(form))})
			.then(function () {
				clearBox();
				reconnect();
			})
			.catch(function (error) {
				status(error.message || 'Không mở được chat, hãy tải lại trang');
			});
	};

	/* Vị trí bong bóng và khung chat */
	function move(x, y) {
		var w = document.documentElement.clientWidth, h = window.innerHeight;
		x = Math.max(8, Math.min(x, w - 68));
		y = Math.max(8, Math.min(y, h - 68));
		bubble.style.left = x + 'px';
		bubble.style.top = y + 'px';
		place();
		return {x: x, y: y};
	}

	function place() {
		if (panel.hidden) { return; }
		var b = bubble.getBoundingClientRect();
		var w = document.documentElement.clientWidth, h = window.innerHeight;
		var pw = panel.offsetWidth, ph = panel.offsetHeight;
		var left = b.left + 30 > w / 2 ? b.right - pw : b.left;
		var top = b.top - ph - 10;
		if (top < 8) { top = b.bottom + 10; }
		panel.style.left = Math.max(8, Math.min(left, w - pw - 8)) + 'px';
		panel.style.top = Math.max(8, Math.min(top, h - ph - 8)) + 'px';
	}

	function toggle(open) {
		panel.hidden = !open;
		save('open', open ? '1' : '');
		place();
		markRead();
		if (open && !inputRow.hidden) { input.focus(); }
	}

	var drag = null, dragged = false;
	bubble.onpointerdown = function (e) {
		var b = bubble.getBoundingClientRect();
		drag = {sx: e.clientX, sy: e.clientY, x: b.left, y: b.top};
		dragged = false;
		bubble.setPointerCapture(e.pointerId);
	};
	bubble.onpointermove = function (e) {
		if (!drag) { return; }
		var dx = e.clientX - drag.sx, dy = e.clientY - drag.sy;
		if (dragged || Math.abs(dx) + Math.abs(dy) > 6) {
			dragged = true;
			save('pos', JSON.stringify(move(drag.x + dx, drag.y + dy)));
		}
	};
	bubble.onpointerup = bubble.onpointercancel = function () { drag = null; };
	bubble.onclick = function () {
		if (!dragged) { toggle(panel.hidden); }
		dragged = false;
	};

	function submit() {
		var text = input.value.trim();
		if (!text) { return; }
		withChat(function (id) {
			if (send({type: 'send', requestId: id, content: text})) {
				pending = text;
			}
		});
	}

	q('.cw-send').onclick = submit;
	input.oninput = function () {
		var now = Date.now();
		if (current && now - lastTyping > 2000) {
			lastTyping = now;
			send({type: 'typing', requestId: current});
		}
	};
	q('.cw-sound').onclick = function () {
		muted = !muted;
		save('mute', muted ? '1' : '');
		this.textContent = muted ? '\uD83D\uDD15' : '\uD83D\uDD14';
	};
	document.addEventListener('visibilitychange', markRead);
	q('.cw-map-close').onclick = closeMap;
	mapModal.onclick = function (event) {
		if (event.target === mapModal) { closeMap(); }
	};
	mapRouteButton.onclick = routeToLocation;
	document.addEventListener('keydown', function (event) {
		if (event.key === 'Escape' && !mapModal.hidden) {
			closeMap();
		}
	});

	/* Trả lời nhanh cho điều hành viên: chèn vào ô nhập để sửa trước khi gửi */
	var QUICK = [
		['Chào', 'Xin chào, An Travel có thể hỗ trợ gì cho bạn ạ?'],
		['Xin thông tin', 'Bạn vui lòng cho mình xin tên tour và ngày khởi hành nhé.'],
		['Mã đặt tour', 'Bạn vui lòng gửi giúp mình mã đặt tour để mình kiểm tra nhé.'],
		['Đợi chút', 'Mình đang kiểm tra giúp bạn, bạn đợi một chút nhé.'],
		['Hỏi thêm', 'Bạn có cần mình hỗ trợ thêm gì nữa không ạ?'],
		['Cảm ơn', 'Cảm ơn bạn đã liên hệ An Travel. Chúc bạn một ngày tốt lành!']
	];
	QUICK.forEach(function (pair) {
		var chip = document.createElement('button');
		chip.type = 'button';
		chip.textContent = pair[0];
		chip.title = pair[1];
		chip.onclick = function () {
			input.value = input.value ? input.value + ' ' + pair[1] : pair[1];
			input.focus();
		};
		q('.cw-quick').appendChild(chip);
	});

	var file = q('input[type=file]');
	q('.cw-photo').onclick = function () { file.click(); };
	file.onchange = function () {
		var picked = file.files[0];
		file.value = '';
		if (!picked) { return; }
		if (picked.size > 5 * 1024 * 1024) {
			status('Ảnh tối đa 5 MB');
			return;
		}
		withChat(function (id) { upload(picked, id); });
	};

	function upload(picked, id) {
		var form = new FormData();
		form.append('requestId', id);
		form.append('file', picked);
		status('Đang gửi ảnh...');
		fetch(root.dataset.context + '/chat-image',
				{method: 'POST', headers: {'X-Chat': '1'}, body: form})
			.then(function (r) {
				if (!r.ok) { throw new Error(); }
				return r.text();
			})
			.then(function (name) {
				if (send({type: 'image', requestId: id, content: name})) {
					status('Đã gửi ảnh');
				}
			})
			.catch(function () { status('Không gửi được ảnh (chỉ nhận JPG, PNG)'); });
	}

	q('.cw-place').onclick = function () {
		if (!navigator.geolocation) {
			status('Trình duyệt không lấy được vị trí');
			return;
		}
		if (!window.confirm('Chia sẻ vị trí hiện tại của bạn?')) { return; }
		status('Đang lấy vị trí...');
		navigator.geolocation.getCurrentPosition(function (p) {
			var value = p.coords.latitude.toFixed(6) + ','
					+ p.coords.longitude.toFixed(6);
			withChat(function (id) {
				if (send({type: 'location', requestId: id, content: value})) {
					status('Đã gửi vị trí');
				}
			});
		}, function () {
			status('Không lấy được vị trí, hãy kiểm tra quyền truy cập');
		}, {enableHighAccuracy: true, timeout: 10000});
	};
	input.onkeydown = function (e) {
		if (e.key === 'Enter' && !e.shiftKey && !e.isComposing) {
			e.preventDefault();
			submit();
		}
	};
	panel.onkeydown = function (e) {
		if (e.key === 'Escape') { toggle(false); bubble.focus(); }
	};
	q('.cw-x').onclick = function () { toggle(false); };
	q('.cw-back').onclick = function () { select(0); renderList(); };
	q('.cw-take').onclick = function () { send({type: 'take', requestId: current}); };
	function closeMap() {
		routeRequestId++;
		mapModal.hidden = true;
	}
	root.querySelectorAll('.cw-tabs button').forEach(function (b) {
		b.onclick = function () {
			tab = b.dataset.tab;
			renderList();
		};
	});

	/* Đổi kích thước: kéo góc trên trái, góc dưới phải đứng yên */
	var grip = q('.cw-grip'), sizing = null;

	function resizePanel(width, height, maxWidth, maxHeight) {
		panel.style.width = Math.max(300, Math.min(width, maxWidth)) + 'px';
		panel.style.height = Math.max(360, Math.min(height, maxHeight)) + 'px';
	}

	grip.onpointerdown = function (e) {
		var r = panel.getBoundingClientRect();
		sizing = {x: e.clientX, y: e.clientY, w: r.width, h: r.height,
			right: r.right, bottom: r.bottom};
		grip.setPointerCapture(e.pointerId);
		e.preventDefault();
	};
	grip.onpointermove = function (e) {
		if (!sizing) { return; }
		resizePanel(sizing.w + sizing.x - e.clientX,
				sizing.h + sizing.y - e.clientY,
				sizing.right - 8, sizing.bottom - 8);
		panel.style.left = Math.max(8, sizing.right - panel.offsetWidth) + 'px';
		panel.style.top = Math.max(8, sizing.bottom - panel.offsetHeight) + 'px';
	};
	grip.onpointerup = grip.onpointercancel = function () {
		if (!sizing) { return; }
		sizing = null;
		save('size', panel.offsetWidth + 'x' + panel.offsetHeight);
	};
	grip.ondblclick = function () {
		panel.style.width = panel.style.height = '';
		save('size', '');
		place();
	};
	var size = String(load('size') || '').split('x').map(Number);
	if (size[0] && size[1]) {
		resizePanel(size[0], size[1], size[0], size[1]);
	}

	var pos = null;
	try { pos = JSON.parse(load('pos')); } catch (e) { /* bỏ qua */ }
	function reposition() {
		var p = pos || {x: window.innerWidth, y: window.innerHeight};
		move(p.x, p.y);
	}
	bubble.addEventListener('pointerup', function () {
		try { pos = JSON.parse(load('pos')); } catch (e) { /* bỏ qua */ }
	});
	window.addEventListener('resize', reposition);
	panel.hidden = load('open') !== '1';
	// @webpush: mở khung chat khi vào từ thông báo
	if (/[?&]openChat=1(&|$)/.test(location.search)) {
		panel.hidden = false;
	}
	view();
	renderList();
	reposition();

	setInterval(function () {
		if (socket && socket.readyState === WebSocket.OPEN) {
			send({type: 'ping'});
		}
	}, 30000);
	setInterval(function () {
		fetch(location.href, {method: 'HEAD'});
	}, 300000);
	if (guest) {
		resume();
	} else {
		connect();
		if (!staff) { askClaim(); }
	}
})();
