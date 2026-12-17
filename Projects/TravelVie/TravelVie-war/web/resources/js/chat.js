(function () {
	var root = document.getElementById('chatWidget');
	if (!root) { return; }
	var staff = root.dataset.role !== 'CUSTOMER';
	var me = Number(root.dataset.user);
	var KEY = 'chat' + me;
	var socket, current = 0, delay = 1000, seen = {}, pending = null;
	var items = [], unread = {}, lastId = 0, waiting = null, tab = 'mine', prevWaiting = -1, muted = false;

	root.innerHTML =
		'<button type="button" class="cw-bubble" aria-label="Mở chat">'
		+ '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 4h16a2 2 0 012 2v9a2 2 0 01-2 2H10l-5 4v-4H4a2 2 0 01-2-2V6a2 2 0 012-2z"/></svg>'
		+ '<span class="cw-badge" hidden></span></button>'
		+ '<section class="cw-panel" hidden aria-label="Chat hỗ trợ">'
		+ '<header><button type="button" class="cw-back" hidden aria-label="Quay lại">&#8249;</button>'
		+ '<div class="cw-head"><strong></strong><small></small></div>'
		+ '<button type="button" class="cw-take" hidden>Nhận</button>'
		+ '<button type="button" class="cw-sound" aria-label="Bật tắt âm báo" title="Bật/tắt âm báo">&#128276;</button>'
		+ '<button type="button" class="cw-x" aria-label="Thu nhỏ">&#215;</button></header>'
		+ '<nav class="cw-tabs" hidden><button type="button" data-tab="wait">Đang chờ</button>'
		+ '<button type="button" data-tab="mine">Của tôi</button>'
		+ '<button type="button" data-tab="closed">Đã đóng</button></nav>'
		+ '<ul class="cw-list" hidden></ul><div class="cw-msgs"></div>'
		+ '<div class="cw-typing" hidden>Đang nhập<i>...</i></div><div class="cw-quick" hidden></div>'
		+ '<div class="cw-input"><input type="file" accept="image/jpeg,image/png" hidden>'
		+ '<button type="button" class="cw-tool cw-photo" aria-label="Gửi ảnh" title="Gửi ảnh">&#128247;</button>'
		+ '<button type="button" class="cw-tool cw-place" aria-label="Gửi vị trí" title="Gửi vị trí">&#128205;</button>'
		+ '<textarea rows="1" maxlength="2000" placeholder="Nhập tin nhắn..."></textarea>'
		+ '<button type="button" class="cw-send" aria-label="Gửi">&#10148;</button></div></section>';

	var q = function (s) { return root.querySelector(s); };
	var bubble = q('.cw-bubble'), panel = q('.cw-panel'), box = q('.cw-msgs');
	var list = q('.cw-list'), input = q('textarea'), inputRow = q('.cw-input');
	var title = q('.cw-head strong'), sub = q('.cw-head small');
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
			row.appendChild(link('https://www.google.com/maps?q='
					+ encodeURIComponent(m.content),
					document.createTextNode('\uD83D\uDCCD Xem vị trí trên bản đồ')));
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
			}
		}
		badge();
	}

	/* Khách chưa có phiên mở thì tạo phiên rồi mới gửi */
	function withChat(action) {
		if (current) {
			action(current);
		} else if (!staff) {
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
			if (event.code === 1008) {
				status('Hết phiên, vui lòng đăng nhập lại');
				return;
			}
			status('Mất kết nối, đang thử lại...');
			setTimeout(connect, delay);
			delay = Math.min(delay * 2, 30000);
		};
	}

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
	root.querySelectorAll('.cw-tabs button').forEach(function (b) {
		b.onclick = function () {
			tab = b.dataset.tab;
			renderList();
		};
	});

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
	view();
	renderList();
	reposition();

	setInterval(function () {
		if (socket.readyState === WebSocket.OPEN) { send({type: 'ping'}); }
	}, 30000);
	setInterval(function () {
		fetch(location.href, {method: 'HEAD'});
	}, 300000);
	connect();
})();
